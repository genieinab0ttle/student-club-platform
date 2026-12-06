package kz.sdu.clubs.meetings.service;

import java.time.*;
import java.util.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.meetings.event.*;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.meetings.repository.MeetingRepository;
import kz.sdu.clubs.shared.SchedulingLock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class MeetingService {

  private final MeetingRepository repository;
  private final ApplicationEventPublisher publisher;
  private final AccountService accounts;
  private final SchedulingLock schedulingLock;
  private final kz.sdu.clubs.rooms.service.RoomApprovalQuery approvals;

  public MeetingService(
    MeetingRepository repository,
    ApplicationEventPublisher publisher,
    AccountService accounts,
    SchedulingLock schedulingLock,
    kz.sdu.clubs.rooms.service.RoomApprovalQuery approvals
  ) {
    this.repository = repository;
    this.publisher = publisher;
    this.accounts = accounts;
    this.schedulingLock = schedulingLock;
    this.approvals = approvals;
  }

  private AppUser user(String email, boolean write) {
    AppUser user = accounts.findByEmail(email);
    if (
      (write && user.getRole() != Role.CLUB_HEAD) ||
      (!write &&
        user.getRole() != Role.CLUB_HEAD &&
        user.getRole() != Role.MEMBER) ||
      user.getClubCode() == null ||
      user.getClubCode().isBlank()
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "Club access denied"
    );
    return user;
  }

  private Meeting owned(Long id, AppUser user) {
    Meeting m = repository
      .findById(id)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting not found")
      );
    if (
      !Objects.equals(m.getClubCode(), user.getClubCode())
    ) throw new ResponseStatusException(
      HttpStatus.NOT_FOUND,
      "Meeting not found"
    );
    return m;
  }

  private void validate(MeetingInput input) {
    if (
      input.capacity() < 1 || input.capacity() > 10000
    ) throw new IllegalArgumentException(
      "Capacity must be between 1 and 10000"
    );
    if (
      input.date().isBefore(LocalDate.now())
    ) throw new IllegalArgumentException("Meeting date cannot be in the past");
    if (
      !input.endTime().isAfter(input.time())
    ) throw new IllegalArgumentException(
      "End time must be later than start time"
    );
  }

  private void fill(Meeting m, MeetingInput input) {
    m.setTitle(input.title().trim());
    m.setDate(input.date());
    m.setTime(input.time());
    m.setEndTime(input.endTime());
    m.setLocation(input.location().trim());
    m.setAudience(input.audience());
    m.setCapacity(input.capacity());
  }

  public Meeting createMeeting(MeetingInput input, String email) {
    AppUser user = user(email, true);
    validate(input);
    Meeting m = new Meeting();
    fill(m, input);
    m.setClubCode(user.getClubCode());
    Meeting saved = repository.saveAndFlush(m);
    publisher.publishEvent(
      new MeetingCreated(
        UUID.randomUUID().toString(),
        saved.getId(),
        Instant.now(),
        saved.getTitle()
      )
    );
    return saved;
  }

  @Transactional(readOnly = true)
  public List<Meeting> getMeetings(String email, LocalDate date) {
    AppUser user = user(email, false);
    return repository
      .findByClubCodeOrderByDateAscTimeAsc(user.getClubCode())
      .stream()
      .filter(m -> date == null || date.equals(m.getDate()))
      .filter(m -> user.getRole() == Role.CLUB_HEAD || approvals.isApproved(m))
      .toList();
  }

  public Meeting updateMeeting(Long id, MeetingInput input, String email) {
    AppUser actor = user(email, true);
    schedulingLock.acquire();
    Meeting m = owned(id, actor);
    if ("CANCELLED".equals(m.getStatus())) throw new IllegalArgumentException(
      "Cancelled meetings cannot be edited"
    );
    validate(input);
    publisher.publishEvent(
      new MeetingCapacityChanging(id, input.capacity(), input.audience())
    );
    boolean changed =
      !Objects.equals(m.getDate(), input.date()) ||
      !Objects.equals(m.getTime(), input.time()) ||
      !Objects.equals(m.getEndTime(), input.endTime()) ||
      !Objects.equals(m.getLocation(), input.location().trim()) ||
      approvals
        .approved(id)
        .map(a -> input.capacity() > a.roomCapacity())
        .orElse(false);
    fill(m, input);
    Meeting saved = repository.saveAndFlush(m);
    if (changed) publisher.publishEvent(new MeetingScheduleChanged(id));
    publisher.publishEvent(new MeetingCapacityChanged(id));
    return saved;
  }

  public Meeting cancelMeeting(Long id, String email) {
    AppUser actor = user(email, true);
    schedulingLock.acquire();
    Meeting m = owned(id, actor);
    if ("CANCELLED".equals(m.getStatus())) return m;
    m.setStatus("CANCELLED");
    Meeting saved = repository.saveAndFlush(m);
    publisher.publishEvent(new MeetingCancelled(id));
    return saved;
  }

  @Transactional(readOnly = true)
  public List<Meeting> listForEvents() {
    return repository.findAll();
  }

  @Transactional(readOnly = true)
  public Meeting getForEvents(Long id) {
    return repository
      .findById(id)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found")
      );
  }

  public void confirmRoom(Long id, String roomName) {
    getForEvents(id).setLocation(roomName);
  }

  public void roomSelectionChanged(Long id) {
    publisher.publishEvent(new MeetingScheduleChanged(id));
  }

  // Rooms must use this service, not the Meetings repository.
  @Transactional(readOnly = true)
  public Meeting requireActiveMeetingForClub(Long id, String clubCode) {
    Meeting m = repository
      .findById(id)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting not found")
      );
    if (
      !Objects.equals(clubCode, m.getClubCode())
    ) throw new ResponseStatusException(
      HttpStatus.NOT_FOUND,
      "Meeting not found"
    );
    if ("CANCELLED".equals(m.getStatus())) throw new IllegalArgumentException(
      "Meeting is cancelled"
    );
    return m;
  }
}
