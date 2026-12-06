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
    int registeredCount,
    int availableSeats,
    RegistrationStatus myStatus
  ) {}

  public record RegistrationView(
    Long eventId,
    String title,
    LocalDate date,
    LocalTime time,
    LocalTime endTime,
    String confirmedRoom,
    RegistrationStatus status
  ) {}

  public record Participant(
    String name,
    String email,
    RegistrationStatus status
  ) {}

  private AppUser student(String email) {
    return access.require(email, Role.STUDENT, Role.MEMBER, Role.CLUB_HEAD);
  }

  private boolean canAttend(Meeting m, AppUser u) {
    return (
      m.getAudience() == Audience.PUBLIC ||
      ((u.getRole() == Role.MEMBER || u.getRole() == Role.CLUB_HEAD) &&
        Objects.equals(u.getClubCode(), m.getClubCode()))
    );
  }

  private boolean open(Meeting m) {
    return (
      "ACTIVE".equals(m.getStatus()) &&
      LocalDateTime.of(m.getDate(), m.getTime()).isAfter(LocalDateTime.now()) &&
      approvals.isApproved(m)
    );
  }

  private List<EventRegistration> rows(Long id) {
    return registrations.findByMeetingIdOrderByRequestedAtAscIdAsc(id);
  }

  private int count(Long id) {
    return (int) rows(id)
      .stream()
      .filter(r -> r.getStatus() == RegistrationStatus.CONFIRMED)
      .count();
  }

  private RegistrationView view(EventRegistration r) {
    return new RegistrationView(
      r.getMeetingId(),
      r.getEventTitle(),
      r.getEventDate(),
      r.getStartTime(),
      r.getEndTime(),
      r.getRoomName(),
      r.getStatus()
    );
  }

  private EventView view(Meeting m, String email) {
    var room = approvals.approved(m.getId()).orElseThrow();
    int count = count(m.getId());
    var own = registrations.findByMeetingIdAndStudentEmail(m.getId(), email);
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
      own.map(EventRegistration::getStatus).orElse(null)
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
  public List<RegistrationView> mine(String email) {
    student(email);
    return registrations
      .findByStudentEmailOrderByRequestedAtDesc(email)
      .stream()
      .map(this::view)
      .toList();
  }

  public RegistrationView register(Long id, String email) {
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
    if (
      existing.isPresent() &&
      existing.get().getStatus() == RegistrationStatus.CONFIRMED
    ) return view(existing.get());
    if (count(id) >= m.getCapacity()) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Registration is closed: no places available"
    );
    var r = existing.orElseGet(() ->
      new EventRegistration(id, email, u.getDisplayName())
    );
    r.snapshot(
      m.getTitle(),
      m.getDate(),
      m.getTime(),
      m.getEndTime(),
      approvals.approved(id).orElseThrow().roomName()
    );
    r.setStatus(RegistrationStatus.CONFIRMED);
    registrations.saveAndFlush(r);
    log.info(
      "Student registered: eventId={}, registrationId={}",
      id,
      r.getId()
    );
    return view(r);
  }

  public RegistrationView cancel(Long id, String email) {
    student(email);
    lock.acquire();
    var r = registrations
      .findByMeetingIdAndStudentEmail(id, email)
      .orElseThrow(() ->
        new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Your registration was not found"
        )
      );
    if (r.getStatus() != RegistrationStatus.CONFIRMED) return view(r);
    r.setStatus(RegistrationStatus.CANCELLED);
    registrations.flush();
    log.info(
      "Registration cancelled: eventId={}, registrationId={}",
      id,
      r.getId()
    );
    return view(r);
  }

  @Transactional(readOnly = true)
  public List<Participant> participants(Long id, String email) {
    var u = access.require(email, Role.CLUB_HEAD);
    var m = meetings.getForEvents(id);
    if (
      !Objects.equals(access.club(u), m.getClubCode())
    ) throw new ResponseStatusException(
      HttpStatus.NOT_FOUND,
      "Event not found"
    );
    return rows(id)
      .stream()
      .map(r ->
        new Participant(r.getStudentName(), r.getStudentEmail(), r.getStatus())
      )
      .toList();
  }

  @EventListener
  public void capacityChanging(MeetingCapacityChanging event) {
    int registered = count(event.meetingId());
    if (registered > event.newCapacity()) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Capacity cannot be lower than the number of registered students"
    );
    if (
      meetings.getForEvents(event.meetingId()).getAudience() !=
        event.newAudience() &&
      registered > 0
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Audience cannot change while students are registered. Cancel and recreate the event if needed"
    );
  }

  @EventListener
  public void cancelled(MeetingCancelled event) {
    closeRegistrations(event.meetingId());
  }

  @EventListener
  public void changed(MeetingScheduleChanged event) {
    closeRegistrations(event.meetingId());
  }

  private void closeRegistrations(Long id) {
    for (var r : rows(id))
      if (r.getStatus() == RegistrationStatus.CONFIRMED) r.setStatus(
        RegistrationStatus.CANCELLED_BY_ORGANIZER
      );
    registrations.flush();
    log.info("Registrations cancelled after organizer change: eventId={}", id);
  }
}
