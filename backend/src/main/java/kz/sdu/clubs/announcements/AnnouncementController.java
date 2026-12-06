package kz.sdu.clubs.announcements;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

  private final AnnouncementService service;

  public AnnouncementController(AnnouncementService service) {
    this.service = service;
  }

  public record Input(
    @NotBlank @Size(max = 150) String title,
    @NotBlank @Size(max = 4000) String body
  ) {}

  @GetMapping
  public List<Announcement> list(Principal p) {
    return service.list(p.getName());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Announcement publish(@Valid @RequestBody Input i, Principal p) {
    return service.publish(i.title(), i.body(), p.getName());
  }
}
