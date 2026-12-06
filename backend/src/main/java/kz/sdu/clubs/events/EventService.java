package kz.sdu.clubs.events;

import java.time.*;
import java.util.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.meetings.event.*;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.meetings.service.MeetingService;
import kz.sdu.clubs.rooms.service.RoomApprovalQuery;
import kz.sdu.clubs.shared.SchedulingLock;
import org.slf4j.*;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class EventService {

  private static final Logger log = LoggerFactory.getLogger(EventService.class);
  private final MeetingService meetings;
  private final RoomApprovalQuery approvals;
  private final RegistrationRepository registrations;
  private final AccessPolicy access;
  private final SchedulingLock lock;

  public EventService(
    MeetingService meetings,
    RoomApprovalQuery approvals,
    RegistrationRepository registrations,
    AccessPolicy access,
    SchedulingLock lock
  ) {
    this.meetings = meetings;
    this.approvals = approvals;
    this.registrations = registrations;
    this.access = access;
    this.lock = lock;
  }

  public record EventView(
    Long id,
    String title,
    String clubCode,
    Audience audience,
    LocalDate date,
    LocalTime time,
    LocalTime endTime,
    String confirmedRoom,
    int capacity,
    int reservedCount,
    int availableSeats,
    int waitingCount,
    RegistrationStatus myStatus,
    int waitingPosition
  ) {}

  public record TicketView(
    Long eventId,
    String title,
    LocalDate date,
    LocalTime time,
    LocalTime endTime,
    String confirmedRoom,
    String ticketCode,
    RegistrationStatus status,
    int waitingPosition
  ) {}

  public record Participant(
    String name,
    String email,
    RegistrationStatus status,
    int waitingPosition
  ) {}

  private AppUser student(String email) {
    return access.require(
      email,
      Role.STUDENT,
      Role.MEMBER,
      Role.CANDIDATE,
      Role.CLUB_HEAD
    );
  }

  private boolean canAttend(Meeting m, AppUser u) {
    return (
      m.getAudience() == Audience.PUBLIC ||
      ((u.getRole() == Role.MEMBER || u.getRole() == Role.CLUB_HEAD) &&
        Objects.equals(u.getClubCode(), m.getClubCode()))
    );
  }

  private boolean upcoming(Meeting m) {
    return LocalDateTime.of(m.getDate(), m.getTime()).isAfter(
      LocalDateTime.now()
    );
  }

  private boolean open(Meeting m) {
    return (
      "ACTIVE".equals(m.getStatus()) && upcoming(m) && approvals.isApproved(m)
    );
  }

  private List<EventRegistration> rows(Long id) {
    return registrations.findByMeetingIdOrderByRequestedAtAscIdAsc(id);
  }

  private boolean active(EventRegistration r) {
    return (
      r.getStatus() == RegistrationStatus.CONFIRMED ||
      r.getStatus() == RegistrationStatus.WAITLISTED
    );
  }

  private int confirmed(List<EventRegistration> rows) {
    return (int) rows
      .stream()
      .filter(r -> r.getStatus() == RegistrationStatus.CONFIRMED)
      .count();
  }

  private int position(EventRegistration r, List<EventRegistration> rows) {
    if (r.getStatus() != RegistrationStatus.WAITLISTED) return 0;
    var waiting = rows
      .stream()
      .filter(row -> row.getStatus() == RegistrationStatus.WAITLISTED)
      .toList();
    for (int i = 0; i < waiting.size(); i++) if (
      Objects.equals(waiting.get(i).getId(), r.getId())
    ) return i + 1;
    return 0;
  }

  private TicketView ticket(EventRegistration r) {
    return new TicketView(
      r.getMeetingId(),
      r.getEventTitle(),
      r.getEventDate(),
      r.getStartTime(),
      r.getEndTime(),
      r.getRoomName(),
      r.getTicketCode(),
      r.getStatus(),
      position(r, rows(r.getMeetingId()))
    );
  }

  private EventView view(Meeting m, String email) {
    var room = approvals.approved(m.getId()).orElseThrow();
    var rows = rows(m.getId());
    int count = confirmed(rows);
    var mine = rows
      .stream()
      .filter(r -> r.getStudentEmail().equals(email))
      .findFirst();
    return new EventView(
      m.getId(),
      m.getTitle(),
      m.getClubCode(),
      m.getAudience(),
      m.getDate(),
      m.getTime(),
      m.getEndTime(),
      room.roomName(),
      m.getCapacity(),
      count,
      Math.max(0, m.getCapacity() - count),
      (int) rows
        .stream()
        .filter(r -> r.getStatus() == RegistrationStatus.WAITLISTED)
        .count(),
      mine.map(EventRegistration::getStatus).orElse(null),
      mine.map(r -> position(r, rows)).orElse(0)
    );
  }

  @Transactional(readOnly = true)
  public List<EventView> available(String email) {
    AppUser u = student(email);
    return meetings
      .listForEvents()
      .stream()
      .filter(m -> canAttend(m, u) && open(m))
      .sorted(
        Comparator.comparing(Meeting::getDate).thenComparing(Meeting::getTime)
      )
      .map(m -> view(m, email))
      .toList();
  }

  @Transactional(readOnly = true)
  public List<TicketView> mine(String email) {
    student(email);
    return registrations
      .findByStudentEmailOrderByRequestedAtDesc(email)
      .stream()
      .map(this::ticket)
      .toList();
  }

  public TicketView reserve(Long id, String email) {
    AppUser u = student(email);
    lock.acquire();
    Meeting m = meetings.getForEvents(id);
    if (!canAttend(m, u)) throw new ResponseStatusException(
      HttpStatus.NOT_FOUND,
      "Event not found"
    );
    if (!open(m)) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "This event is not approved or registration is closed"
    );
    var existing = registrations.findByMeetingIdAndStudentEmail(id, email);
    if (existing.isPresent() && active(existing.get())) return ticket(
      existing.get()
    );
    // Promote earlier waiting students before accepting a new confirmed reservation.
    promote(m);
    EventRegistration r = existing.orElseGet(() ->
      new EventRegistration(id, email, u.getDisplayName())
    );
    r.snapshot(
      m.getTitle(),
      m.getDate(),
      m.getTime(),
      m.getEndTime(),
      approvals.approved(id).orElseThrow().roomName()
    );
    r.setStatus(
      confirmed(rows(id)) < m.getCapacity()
        ? RegistrationStatus.CONFIRMED
        : RegistrationStatus.WAITLISTED
    );
    registrations.saveAndFlush(r);
    log.info(
      "Event reservation recorded: eventId={}, registrationId={}, status={}",
      id,
      r.getId(),
      r.getStatus()
    );
    return ticket(r);
  }

  public TicketView cancel(Long id, String email) {
    student(email);
    lock.acquire();
    var r = registrations
      .findByMeetingIdAndStudentEmail(id, email)
      .orElseThrow(() ->
        new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Your reservation was not found"
        )
      );
    if (!active(r)) return ticket(r);
    r.setStatus(RegistrationStatus.CANCELLED);
    registrations.flush();
    Meeting m = meetings.getForEvents(id);
    if (open(m)) promote(m);
    log.info(
      "Event reservation cancelled: eventId={}, registrationId={}",
      id,
      r.getId()
    );
    return ticket(r);
  }

  private void promote(Meeting m) {
    var rows = rows(m.getId());
    int free = m.getCapacity() - confirmed(rows);
    for (var r : rows) {
      if (free <= 0) break;
      if (r.getStatus() != RegistrationStatus.WAITLISTED) continue;
      AppUser u;
      try {
        u = student(r.getStudentEmail());
      } catch (ResponseStatusException e) {
        r.setStatus(RegistrationStatus.CANCELLED_BY_ORGANIZER);
        continue;
      }
      if (!canAttend(m, u)) {
        r.setStatus(RegistrationStatus.CANCELLED_BY_ORGANIZER);
        continue;
      }
      r.setStatus(RegistrationStatus.CONFIRMED);
      free--;
      log.info(
        "Waiting-list reservation promoted: eventId={}, registrationId={}",
        m.getId(),
        r.getId()
      );
    }
    registrations.flush();
  }

  @Transactional(readOnly = true)
  public List<Participant> participants(Long id, String email) {
    AppUser u = access.require(email, Role.CLUB_HEAD);
    Meeting m = meetings.getForEvents(id);
    if (
      !Objects.equals(access.club(u), m.getClubCode())
    ) throw new ResponseStatusException(
      HttpStatus.NOT_FOUND,
      "Event not found"
    );
    var rows = rows(id);
    return rows
      .stream()
      .map(r ->
        new Participant(
          r.getStudentName(),
          r.getStudentEmail(),
          r.getStatus(),
          position(r, rows)
        )
      )
      .toList();
  }

  @EventListener
  public void capacityChanging(MeetingCapacityChanging event) {
    var rows = rows(event.meetingId());
    if (
      confirmed(rows) > event.newCapacity()
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Capacity cannot be lower than the number of confirmed reservations"
    );
    if (
      meetings.getForEvents(event.meetingId()).getAudience() !=
        event.newAudience() &&
      rows.stream().anyMatch(this::active)
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Audience cannot change while reservations are active. Cancel and recreate the event if needed"
    );
  }

  @EventListener
  public void capacityChanged(MeetingCapacityChanged event) {
    Meeting m = meetings.getForEvents(event.meetingId());
    if (open(m)) promote(m);
  }

  @EventListener
  public void cancelled(MeetingCancelled event) {
    cancelForOrganizer(event.meetingId());
  }

  @EventListener
  public void changed(MeetingScheduleChanged event) {
    cancelForOrganizer(event.meetingId());
  }

  private void cancelForOrganizer(Long id) {
    for (var r : rows(id))
      if (active(r)) r.setStatus(RegistrationStatus.CANCELLED_BY_ORGANIZER);
    registrations.flush();
    log.info(
      "Event reservations closed after organizer change: eventId={}",
      id
    );
  }
}
