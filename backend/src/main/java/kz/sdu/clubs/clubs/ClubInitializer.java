package kz.sdu.clubs.clubs;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class ClubInitializer implements CommandLineRunner {

  private final ClubService service;

  public ClubInitializer(ClubService service) {
    this.service = service;
  }

  public void run(String... args) {
    service.initialize();
  }
}
