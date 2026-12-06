package kz.sdu.clubs.interviews;

import java.time.*;
import java.util.*;
import kz.sdu.clubs.accounts.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class InterviewService {

  private final InterviewRepository repository;
  private final AccessPolicy access;

  private final kz.sdu.clubs.meetings.service.MeetingService meetings;
  private final kz.sdu.clubs.rooms.service.RoomApprovalQuery approvals;
  private final kz.sdu.clubs.shared.SchedulingLock schedulingLock;

  public InterviewService(
    InterviewRepository repository,
    AccessPolicy access,
    kz.sdu.clubs.meetings.service.MeetingService meetings,
    kz.sdu.clubs.rooms.service.RoomApprovalQuery approvals,
    kz.sdu.clubs.shared.SchedulingLock schedulingLock
  ) {
    this.meetings = meetings;
    this.approvals = approvals;
    this.schedulingLock = schedulingLock;
    this.repository = repository;
    this.access = access;
  }

  public record View(
    Long id,
    String clubCode,
    String title,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime,
    String location,
    boolean cancelled,
    boolean available,
    boolean mine,
    String candidateEmail
  ) {}

  private boolean upcoming(InterviewSlot s) {
    return LocalDateTime.of(s.getSlotDate(), s.getStartTime()).isAfter(
      LocalDateTime.now()
    );
  }

  private boolean roomApproved(InterviewSlot slot) {
    if (slot.getMeetingId() == null) return "Online".equalsIgnoreCase(
      slot.getLocation()
    );
    var meeting = meetings.getForEvents(slot.getMeetingId());
    return (
      approvals.isApproved(meeting) &&
      slot.getSlotDate().equals(meeting.getDate()) &&
      !slot.getStartTime().isBefore(meeting.getTime()) &&
      !slot.getEndTime().isAfter(meeting.getEndTime())
    );
  }

  private View view(InterviewSlot s, AppUser u) {
    boolean mine = Objects.equals(u.getEmail(), s.getReservedBy());
    boolean head =
      u.getRole() == Role.CLUB_HEAD &&
      Objects.equals(u.getClubCode(), s.getClubCode());
    return new View(
      s.getId(),
      s.getClubCode(),
      s.getTitle(),
      s.getSlotDate(),
      s.getStartTime(),
      s.getEndTime(),
      s.getLocation(),
      s.isCancelled(),
      !s.isCancelled() &&
        s.getReservedBy() == null &&
        upcoming(s) &&
        roomApproved(s),
      mine,
      head || mine ? s.getReservedBy() : null
    );
  }

  @Transactional(readOnly = true)
  public List<View> list(String email) {
    AppUser u = access.require(email, Role.CLUB_HEAD, Role.CANDIDATE);
    return repository
      .findAllByOrderBySlotDateAscStartTimeAsc()
      .stream()
      .filter(
        s ->
          u.getRole() == Role.CANDIDATE ||
          Objects.equals(s.getClubCode(), access.club(u))
      )
      .filter(
        s -> u.getRole() == Role.CLUB_HEAD || s.isCancelled() || roomApproved(s)
      )
      .map(s -> view(s, u))
      .toList();
  }

  public View create(
    String title,
    LocalDate date,
    LocalTime start,
    LocalTime end,
    String location,
    String email
  ) {
    return create(title, date, start, end, location, null, email);
  }

  public View create(
    String title,
    LocalDate date,
    LocalTime start,
    LocalTime end,
    String location,
    Long meetingId,
    String email
  ) {
    AppUser u = access.require(email, Role.CLUB_HEAD);
    schedulingLock.acquire();
    if (!end.isAfter(start)) throw new IllegalArgumentException(
      "End time must be later than start time"
    );
    if (
      !LocalDateTime.of(date, start).isAfter(LocalDateTime.now())
    ) throw new IllegalArgumentException("Interview must start in the future");
    String confirmedLocation = "Online";
    if (meetingId == null) {
      if (
        !"Online".equalsIgnoreCase(location.trim())
      ) throw new IllegalArgumentException(
        "Choose Online or an approved room booking. A typed room name is not an approval."
      );
    } else {
      var meeting = meetings.requireActiveMeetingForClub(
        meetingId,
        access.club(u)
      );
      var approval = approvals
        .approved(meetingId)
        .filter(a -> a.matches(meeting))
        .orElseThrow(() ->
          new ResponseStatusException(
            HttpStatus.CONFLICT,
            "This meeting has no approved room"
          )
        );
      if (
        !date.equals(meeting.getDate()) ||
        start.isBefore(meeting.getTime()) ||
        end.isAfter(meeting.getEndTime())
      ) throw new IllegalArgumentException(
        "Interview time must fit inside the approved meeting's room booking"
      );
      boolean overlap = repository
        .findByMeetingId(meetingId)
        .stream()
        .anyMatch(
          s ->
            !s.isCancelled() &&
            s.getStartTime().isBefore(end) &&
            s.getEndTime().isAfter(start)
        );
      if (overlap) throw new ResponseStatusException(
        HttpStatus.CONFLICT,
        "Interview slots in the same room booking cannot overlap"
      );
      confirmedLocation = approval.roomName();
    }
    var slot = new InterviewSlot(
      access.club(u),
      title.trim(),
      date,
      start,
      end,
      confirmedLocation
    );
    slot.setMeetingId(meetingId);
    return view(repository.save(slot), u);
  }

  private InterviewSlot locked(Long id) {
    return repository
      .lockById(id)
      .orElseThrow(() ->
        new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Interview slot not found"
        )
      );
  }

  public View reserve(Long id, String email) {
    AppUser u = access.require(email, Role.CANDIDATE);
    schedulingLock.acquire();
    InterviewSlot s = locked(id);
    if (
      s.isCancelled() || !upcoming(s) || !roomApproved(s)
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "This interview is not available"
    );
    if (Objects.equals(s.getReservedBy(), email)) return view(s, u);
    if (s.getReservedBy() != null) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "This slot is already reserved"
    );
    s.setReservedBy(email);
    return view(s, u);
  }

  public View release(Long id, String email) {
    AppUser u = access.require(email, Role.CANDIDATE);
    InterviewSlot s = locked(id);
    if (
      s.getReservedBy() != null && !Objects.equals(s.getReservedBy(), email)
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "This is not your reservation"
    );
    s.setReservedBy(null);
    return view(s, u);
  }

  public View cancel(Long id, String email) {
    AppUser u = access.require(email, Role.CLUB_HEAD);
    InterviewSlot s = locked(id);
    if (
      !Objects.equals(access.club(u), s.getClubCode())
    ) throw new ResponseStatusException(
      HttpStatus.NOT_FOUND,
      "Interview slot not found"
    );
    s.setCancelled(true);
    s.setReservedBy(null);
    return view(s, u);
  }

  @org.springframework.context.event.EventListener
  public void meetingCancelled(
    kz.sdu.clubs.meetings.event.MeetingCancelled event
  ) {
    cancelForMeeting(event.meetingId());
  }

  @org.springframework.context.event.EventListener
  public void meetingChanged(
    kz.sdu.clubs.meetings.event.MeetingScheduleChanged event
  ) {
    cancelForMeeting(event.meetingId());
  }

  private void cancelForMeeting(Long meetingId) {
    for (var slot : repository.findByMeetingId(meetingId)) {
      var locked = locked(slot.getId());
      locked.setCancelled(true);
      locked.setReservedBy(null);
    }
  }
}
