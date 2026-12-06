package kz.sdu.clubs.clubs;

import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clubs")
public class ClubController {

  private final ClubService service;

  public ClubController(ClubService service) {
    this.service = service;
  }

  @GetMapping
  public List<Club> list() {
    return service.list();
  }
}
