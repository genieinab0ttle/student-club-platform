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

  public InterviewService(InterviewRepository repository, AccessPolicy access) {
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
      !s.isCancelled() && s.getReservedBy() == null && upcoming(s),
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
    AppUser u = access.require(email, Role.CLUB_HEAD);
    if (!end.isAfter(start)) throw new IllegalArgumentException(
      "End time must be later than start time"
    );
    if (
      !LocalDateTime.of(date, start).isAfter(LocalDateTime.now())
    ) throw new IllegalArgumentException("Interview must start in the future");
    return view(
      repository.save(
        new InterviewSlot(
          access.club(u),
          title.trim(),
          date,
          start,
          end,
          location.trim()
        )
      ),
      u
    );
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
    InterviewSlot s = locked(id);
    if (s.isCancelled() || !upcoming(s)) throw new ResponseStatusException(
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
}
