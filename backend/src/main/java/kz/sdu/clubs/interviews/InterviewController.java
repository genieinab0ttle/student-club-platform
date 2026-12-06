package kz.sdu.clubs.interviews;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

  private final InterviewService service;

  public InterviewController(InterviewService service) {
    this.service = service;
  }

  public record Input(
    @NotBlank @Size(max = 150) String title,
    @NotNull LocalDate date,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime,
    @NotBlank @Size(max = 150) String location,
    Long meetingId
  ) {}

  @GetMapping
  public List<InterviewService.View> list(Principal p) {
    return service.list(p.getName());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public InterviewService.View create(
    @Valid @RequestBody Input i,
    Principal p
  ) {
    return service.create(
      i.title(),
      i.date(),
      i.startTime(),
      i.endTime(),
      i.location(),
      i.meetingId(),
      p.getName()
    );
  }

  @PostMapping("/{id}/reserve")
  public InterviewService.View reserve(@PathVariable Long id, Principal p) {
    return service.reserve(id, p.getName());
  }

  @PostMapping("/{id}/release")
  public InterviewService.View release(@PathVariable Long id, Principal p) {
    return service.release(id, p.getName());
  }

  @PostMapping("/{id}/cancel")
  public InterviewService.View cancel(@PathVariable Long id, Principal p) {
    return service.cancel(id, p.getName());
  }
}
