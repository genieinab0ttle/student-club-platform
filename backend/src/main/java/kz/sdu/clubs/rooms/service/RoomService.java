package kz.sdu.clubs.rooms.service;

import java.time.*;
import java.util.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.meetings.model.Meeting;
import kz.sdu.clubs.meetings.service.MeetingService;
import kz.sdu.clubs.rooms.model.*;
import kz.sdu.clubs.rooms.repository.*;
import kz.sdu.clubs.shared.SchedulingLock;
import org.slf4j.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class RoomService {

  private static final Logger log = LoggerFactory.getLogger(RoomService.class);
  private final RoomRepository rooms;
  private final RoomRequestRepository requests;
  private final MeetingService meetings;
  private final AccountService accounts;
  private final SchedulingLock lock;
  private static final List<RequestStatus> LIVE = List.of(
    RequestStatus.PENDING,
    RequestStatus.APPROVED
  );

  public RoomService(
    RoomRepository rooms,
    RoomRequestRepository requests,
    MeetingService meetings,
    AccountService accounts,
    SchedulingLock lock
  ) {
    this.rooms = rooms;
    this.requests = requests;
    this.meetings = meetings;
    this.accounts = accounts;
    this.lock = lock;
  }

  public record RoomView(Long id, String name, int capacity) {}

  public record RequestView(
    Long id,
    Long meetingId,
    Long roomId,
    String roomName,
    String clubCode,
    String meetingTitle,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime,
    RequestStatus status,
    Instant createdAt,
    String decidedBy
  ) {}

  private RequestView view(RoomRequest r) {
    return new RequestView(
      r.getId(),
      r.getMeetingId(),
      r.getRoom().getId(),
      r.getRoom().getName(),
      r.getClubCode(),
      r.getMeetingTitle(),
      r.getMeetingDate(),
      r.getStartTime(),
      r.getEndTime(),
      r.getStatus(),
      r.getCreatedAt(),
      r.getDecidedBy()
    );
  }

  private AppUser user(String email, Role... roles) {
    AppUser user = accounts.findByEmail(email);
    if (
      !Arrays.asList(roles).contains(user.getRole())
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "You do not have permission"
    );
    if (
      user.getRole() != Role.ROOM_COORDINATOR &&
      (user.getClubCode() == null || user.getClubCode().isBlank())
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "Club membership required"
    );
    return user;
  }

  @Transactional(readOnly = true)
  public List<RoomView> listRooms(String email) {
    user(email, Role.CLUB_HEAD, Role.MEMBER, Role.ROOM_COORDINATOR);
    return rooms
      .findAllByOrderByNameAsc()
      .stream()
      .map(r -> new RoomView(r.getId(), r.getName(), r.getCapacity()))
      .toList();
  }

  @Transactional(readOnly = true)
  public List<RequestView> listRequests(String email) {
    AppUser u = user(email, Role.CLUB_HEAD, Role.MEMBER, Role.ROOM_COORDINATOR);
    List<RoomRequest> result =
      u.getRole() == Role.ROOM_COORDINATOR
        ? requests.findAllByOrderByIdDesc()
        : requests.findByClubCodeOrderByIdDesc(u.getClubCode());
    return result
      .stream()
      .filter(
        r ->
          u.getRole() != Role.MEMBER || r.getStatus() == RequestStatus.APPROVED
      )
      .map(this::view)
      .toList();
  }

  public RequestView submit(Long meetingId, Long roomId, String email) {
    AppUser u = user(email, Role.CLUB_HEAD);
    lock.acquire();
    Meeting m = meetings.requireActiveMeetingForClub(
      meetingId,
      u.getClubCode()
    );
    if (
      !LocalDateTime.of(m.getDate(), m.getTime()).isAfter(
        LocalDateTime.now()
      ) ||
      m.getEndTime() == null ||
      !m.getEndTime().isAfter(m.getTime())
    ) throw new IllegalArgumentException(
      "Meeting requires a valid current/future date and end time"
    );
    if (
      !requests.findByMeetingIdAndStatusIn(meetingId, LIVE).isEmpty()
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "This meeting already has a pending or approved request"
    );
    Room room = rooms
      .findById(roomId)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found")
      );
    if (
      m.getCapacity() > room.getCapacity()
    ) throw new IllegalArgumentException(
      "Event capacity exceeds the selected room capacity"
    );
    RoomRequest r = requests.saveAndFlush(
      new RoomRequest(
        meetingId,
        room,
        u.getClubCode(),
        m.getTitle(),
        m.getDate(),
        m.getTime(),
        m.getEndTime()
      )
    );
    log.info(
      "Room request submitted: requestId={}, meetingId={}, roomId={}",
      r.getId(),
      meetingId,
      roomId
    );
    return view(r);
  }

  public RequestView decide(Long id, boolean approve, String email) {
    user(email, Role.ROOM_COORDINATOR);
    lock.acquire();
    RoomRequest r = requests
      .findById(id)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found")
      );
    RequestStatus target = approve
      ? RequestStatus.APPROVED
      : RequestStatus.REJECTED;
    if (r.getStatus() == target) return view(r);
    if (
      r.getStatus() != RequestStatus.PENDING
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Only pending requests can be decided"
    );
    if (approve) {
      Meeting m = meetings.requireActiveMeetingForClub(
        r.getMeetingId(),
        r.getClubCode()
      );
      if (
        !Objects.equals(m.getDate(), r.getMeetingDate()) ||
        !Objects.equals(m.getTime(), r.getStartTime()) ||
        !Objects.equals(m.getEndTime(), r.getEndTime()) ||
        !LocalDateTime.of(m.getDate(), m.getTime()).isAfter(LocalDateTime.now())
      ) throw new ResponseStatusException(
        HttpStatus.CONFLICT,
        "Meeting changed. Submit a new request"
      );
      if (
        m.getCapacity() > r.getRoom().getCapacity()
      ) throw new ResponseStatusException(
        HttpStatus.CONFLICT,
        "Event capacity exceeds room capacity"
      );
      boolean conflict = requests
        .findByRoomIdAndStatus(r.getRoom().getId(), RequestStatus.APPROVED)
        .stream()
        .anyMatch(
          b ->
            b.getMeetingDate().equals(r.getMeetingDate()) &&
            b.getStartTime().isBefore(r.getEndTime()) &&
            b.getEndTime().isAfter(r.getStartTime())
        );
      if (conflict) {
        log.warn(
          "Room approval conflict: requestId={}, roomId={}",
          id,
          r.getRoom().getId()
        );
        throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Room is already booked for an overlapping time"
        );
      }
    }
    if (approve) meetings.confirmRoom(r.getMeetingId(), r.getRoom().getName());
    r.setStatus(target);
    r.setDecidedBy(email);
    requests.saveAndFlush(r);
    log.info("Room request decision: requestId={}, status={}", id, target);
    return view(r);
  }

  public Meeting createAndRequest(
    kz.sdu.clubs.meetings.model.MeetingInput input,
    Long roomId,
    String email
  ) {
    user(email, Role.CLUB_HEAD);
    lock.acquire();
    Room room = rooms
      .findById(roomId)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found")
      );
    if (
      input.capacity() > room.getCapacity()
    ) throw new IllegalArgumentException(
      "Event capacity exceeds room capacity"
    );
    var checked = new kz.sdu.clubs.meetings.model.MeetingInput(
      input.title(),
      input.date(),
      input.time(),
      input.endTime(),
      room.getName(),
      input.audience(),
      input.capacity()
    );
    Meeting m = meetings.createMeeting(checked, email);
    submit(m.getId(), roomId, email);
    return m;
  }

  public Meeting updateAndRequest(
    Long id,
    kz.sdu.clubs.meetings.model.MeetingInput input,
    Long roomId,
    String email
  ) {
    user(email, Role.CLUB_HEAD);
    lock.acquire();
    Room room = rooms
      .findById(roomId)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found")
      );
    if (
      input.capacity() > room.getCapacity()
    ) throw new IllegalArgumentException(
      "Event capacity exceeds room capacity"
    );
    var checked = new kz.sdu.clubs.meetings.model.MeetingInput(
      input.title(),
      input.date(),
      input.time(),
      input.endTime(),
      room.getName(),
      input.audience(),
      input.capacity()
    );
    Meeting m = meetings.updateMeeting(id, checked, email);
    var live = requests.findByMeetingIdAndStatusIn(id, LIVE);
    if (live.stream().anyMatch(r -> !r.getRoom().getId().equals(roomId))) {
      meetings.roomSelectionChanged(id);
      live = List.of();
    }
    if (live.isEmpty()) submit(id, roomId, email);
    return m;
  }

  public void invalidateMeeting(Long meetingId, boolean cancelled) {
    lock.acquire();
    for (RoomRequest r : requests.findByMeetingIdAndStatusIn(meetingId, LIVE)) {
      r.setStatus(
        cancelled ? RequestStatus.CANCELLED : RequestStatus.INVALIDATED
      );
      log.info(
        "Room reservation released: requestId={}, status={}",
        r.getId(),
        r.getStatus()
      );
    }
    requests.flush();
  }

  public void seedRooms() {
    lock.initialize();
    for (String name : List.of("h01", "h02", "g108"))
      if (rooms.findByName(name).isEmpty()) rooms.save(
        new Room(name, name.equals("g108") ? 40 : name.equals("h02") ? 20 : 30)
      );
  }
}
