package kz.sdu.clubs.events;

import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/events")
public class EventController {

  private final EventService service;

  public EventController(EventService service) {
    this.service = service;
  }

  @GetMapping
  public List<EventService.EventView> available(Principal p) {
    return service.available(p.getName());
  }

  @GetMapping("/my-registrations")
  public List<EventService.RegistrationView> mine(Principal p) {
    return service.mine(p.getName());
  }

  @GetMapping("/{id}/participants")
  public List<EventService.Participant> participants(
    @PathVariable Long id,
    Principal p
  ) {
    return service.participants(id, p.getName());
  }

  @PostMapping("/{id}/register")
  public EventService.RegistrationView register(
    @PathVariable Long id,
    Principal p
  ) {
    return service.register(id, p.getName());
  }

  @PostMapping("/{id}/cancel")
  public EventService.RegistrationView cancel(
    @PathVariable Long id,
    Principal p
  ) {
    return service.cancel(id, p.getName());
  }
}
