package kz.sdu.clubs.demo;

import java.math.BigDecimal;
import java.time.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.announcements.AnnouncementService;
import kz.sdu.clubs.budget.BudgetService;
import kz.sdu.clubs.interviews.InterviewService;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.rooms.service.RoomService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Explicit sample data for the isolated H2 demo only. */
@Component
@Profile("demo")
@Order(20)
public class DemoWorkspace implements CommandLineRunner {

  private final AnnouncementService announcements;
  private final InterviewService interviews;
  private final BudgetService budgets;
  private final RoomService rooms;
  private final AppUserRepository users;
  private final PasswordEncoder encoder;

  @Value("${demo.accounts.head-email}")
  private String head;

  @Value("${demo.accounts.finance-email}")
  private String finance;

  @Value("${demo.accounts.coordinator-email}")
  private String coordinator;

  @Value("${DEMO_PASSWORD}")
  private String password;

  public DemoWorkspace(
    AnnouncementService a,
    InterviewService i,
    BudgetService b,
    RoomService r,
    AppUserRepository u,
    PasswordEncoder encoder
  ) {
    announcements = a;
    interviews = i;
    budgets = b;
    rooms = r;
    users = u;
    this.encoder = encoder;
  }

  public void run(String... args) {
    add("secondstudent@sdu.edu.kz", "Second SDU Student", Role.STUDENT, null);
    add(
      "roboticshead@sdu.edu.kz",
      "Robotics Club Head",
      Role.CLUB_HEAD,
      "ROBOTICS"
    );
    var date = LocalDate.now().plusDays(1);
    var h01 = rooms
      .listRooms(head)
      .stream()
      .filter(r -> r.name().equals("h01"))
      .findFirst()
      .orElseThrow();
    var h02 = rooms
      .listRooms(head)
      .stream()
      .filter(r -> r.name().equals("h02"))
      .findFirst()
      .orElseThrow();
    var g108 = rooms
      .listRooms(head)
      .stream()
      .filter(r -> r.name().equals("g108"))
      .findFirst()
      .orElseThrow();
    var workshop = rooms.createAndRequest(
      new MeetingInput(
        "Campus ideas workshop",
        date,
        LocalTime.of(16, 0),
        LocalTime.of(17, 30),
        "h01",
        Audience.PUBLIC,
        1
      ),
      h01.id(),
      head
    );
    approve(workshop.getId(), head);
    var privateMeeting = rooms.createAndRequest(
      new MeetingInput(
        "Winx team planning",
        date.plusDays(2),
        LocalTime.of(14, 0),
        LocalTime.of(15, 0),
        "h02",
        Audience.CLUB_ONLY,
        10
      ),
      h02.id(),
      head
    );
    approve(privateMeeting.getId(), head);
    rooms.createAndRequest(
      new MeetingInput(
        "Student project showcase — pending",
        date.plusDays(4),
        LocalTime.of(15, 0),
        LocalTime.of(16, 0),
        "g108",
        Audience.PUBLIC,
        15
      ),
      g108.id(),
      head
    );
    var robotics = rooms.createAndRequest(
      new MeetingInput(
        "Robotics open demonstration",
        date.plusDays(1),
        LocalTime.of(14, 0),
        LocalTime.of(15, 0),
        "g108",
        Audience.PUBLIC,
        10
      ),
      g108.id(),
      "roboticshead@sdu.edu.kz"
    );
    approve(robotics.getId(), "roboticshead@sdu.edu.kz");
    announcements.publish(
      "Next club meeting",
      "Our team planning meeting is approved. Members can see it in Meetings and reserve a place in Events.",
      head
    );
    interviews.create(
      "Meet the Winx team",
      date.plusDays(1),
      LocalTime.of(12, 0),
      LocalTime.of(12, 30),
      "Online",
      head
    );
    interviews.create(
      "Winx on-campus interview",
      privateMeeting.getDate(),
      LocalTime.of(14, 0),
      LocalTime.of(14, 30),
      "Approved room",
      privateMeeting.getId(),
      head
    );
    budgets.allocate("WINX", new BigDecimal("100000.00"), finance);
    budgets.record(
      "WINX",
      new BigDecimal("12500.00"),
      LocalDate.now(),
      "Workshop stationery",
      "DEMO-RECEIPT-001",
      head
    );
  }

  private void approve(Long meetingId, String email) {
    var request = rooms
      .listRequests(email)
      .stream()
      .filter(
        r ->
          r.meetingId().equals(meetingId) &&
          r.status() == kz.sdu.clubs.rooms.model.RequestStatus.PENDING
      )
      .findFirst()
      .orElseThrow();
    rooms.decide(request.id(), true, coordinator);
  }

  private void add(String email, String name, Role role, String club) {
    if (users.findByEmail(email).isEmpty()) users.save(
      new AppUser(email, encoder.encode(password), name, role, club)
    );
  }
}
