package kz.sdu.clubs.demo;

import java.math.BigDecimal;
import java.time.*;
import kz.sdu.clubs.announcements.AnnouncementService;
import kz.sdu.clubs.budget.BudgetService;
import kz.sdu.clubs.interviews.InterviewService;
import kz.sdu.clubs.meetings.model.MeetingInput;
import kz.sdu.clubs.meetings.service.MeetingService;
import kz.sdu.clubs.rooms.service.RoomService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Explicit demo-profile sample data; never runs against the normal PostgreSQL profile. */
@Component
@Profile("demo")
@Order(20)
public class DemoWorkspace implements CommandLineRunner {

  private final MeetingService meetings;
  private final AnnouncementService announcements;
  private final InterviewService interviews;
  private final BudgetService budgets;
  private final RoomService rooms;

  @Value("${demo.accounts.head-email}")
  private String head;

  @Value("${demo.accounts.finance-email}")
  private String finance;

  public DemoWorkspace(
    MeetingService m,
    AnnouncementService a,
    InterviewService i,
    BudgetService b,
    RoomService r
  ) {
    meetings = m;
    announcements = a;
    interviews = i;
    budgets = b;
    rooms = r;
  }

  public void run(String... args) {
    var date = LocalDate.now().plusDays(1);
    var meeting = meetings.createMeeting(
      new MeetingInput(
        "Campus ideas workshop",
        date,
        LocalTime.of(16, 0),
        LocalTime.of(17, 30),
        "h01"
      ),
      head
    );
    meetings.createMeeting(
      new MeetingInput(
        "Team planning session",
        date.plusDays(2),
        LocalTime.of(14, 0),
        LocalTime.of(15, 0),
        "h02"
      ),
      head
    );
    rooms.submit(meeting.getId(), rooms.listRooms(head).get(0).id(), head);
    announcements.publish(
      "A new week, new ideas",
      "Bring your ideas to our next workshop. The room request is waiting for coordinator approval.",
      head
    );
    interviews.create(
      "Meet the Winx team",
      date.plusDays(1),
      LocalTime.of(12, 0),
      LocalTime.of(12, 30),
      "g108",
      head
    );
    interviews.create(
      "Meet the Winx team",
      date.plusDays(1),
      LocalTime.of(12, 30),
      LocalTime.of(13, 0),
      "g108",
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
}
