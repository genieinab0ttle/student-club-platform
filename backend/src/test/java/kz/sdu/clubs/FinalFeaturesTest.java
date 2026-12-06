package kz.sdu.clubs;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.concurrent.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.announcements.*;
import kz.sdu.clubs.budget.*;
import kz.sdu.clubs.interviews.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class FinalFeaturesTest {

  @Autowired
  AppUserRepository users;

  @Autowired
  AnnouncementService announcements;

  @Autowired
  AnnouncementRepository announcementRows;

  @Autowired
  InterviewService interviews;

  @Autowired
  InterviewRepository slots;

  @Autowired
  BudgetService budgets;

  @Autowired
  BudgetRepository budgetRows;

  @Autowired
  ExpenseRepository expenses;

  @BeforeEach
  void setup() {
    cleanup();
    users.save(
      new AppUser("head@final.local", "unused", "Head", Role.CLUB_HEAD, "WINX")
    );
    users.save(
      new AppUser(
        "other@final.local",
        "unused",
        "Other",
        Role.CLUB_HEAD,
        "ROBOTICS"
      )
    );
    users.save(
      new AppUser("member@final.local", "unused", "Member", Role.MEMBER, "WINX")
    );
    users.save(
      new AppUser(
        "candidate@final.local",
        "unused",
        "Candidate",
        Role.CANDIDATE,
        null
      )
    );
    users.save(
      new AppUser(
        "second@final.local",
        "unused",
        "Second",
        Role.CANDIDATE,
        null
      )
    );
    users.save(
      new AppUser(
        "finance@final.local",
        "unused",
        "Finance",
        Role.FINANCE_STAFF,
        null
      )
    );
  }

  @AfterEach
  void cleanup() {
    announcementRows.deleteAll();
    slots.deleteAll();
    expenses.deleteAll();
    budgetRows.deleteAll();
    for (String email : new String[] {
      "head",
      "other",
      "member",
      "candidate",
      "second",
      "finance",
    })
      users.findByEmail(email + "@final.local").ifPresent(users::delete);
  }

  private InterviewService.View slot() {
    return interviews.create(
      "Club interview",
      LocalDate.now().plusDays(1),
      LocalTime.of(15, 0),
      LocalTime.of(15, 30),
      "Online",
      "head@final.local"
    );
  }

  @Test
  void announcementPersistsAndIsVisibleOnlyToOwnClub() {
    announcements.publish(
      "Welcome",
      "Our first meeting is tomorrow.",
      "head@final.local"
    );
    assertEquals(1, announcementRows.count());
    assertEquals(
      "Welcome",
      announcements.list("member@final.local").get(0).getTitle()
    );
    assertTrue(announcements.list("other@final.local").isEmpty());
  }

  @Test
  void memberCannotPublishAnnouncement() {
    assertEquals(
      403,
      assertThrows(ResponseStatusException.class, () ->
        announcements.publish("Title", "Text", "member@final.local")
      )
        .getStatusCode()
        .value()
    );
    assertEquals(0, announcementRows.count());
  }

  @Test
  void duplicateReservationIsIdempotentAndReleaseMakesSlotAvailable() {
    Long id = slot().id();
    interviews.reserve(id, "candidate@final.local");
    interviews.reserve(id, "candidate@final.local");
    assertTrue(interviews.list("candidate@final.local").get(0).mine());
    assertThrows(ResponseStatusException.class, () ->
      interviews.reserve(id, "second@final.local")
    );
    interviews.release(id, "candidate@final.local");
    assertTrue(interviews.reserve(id, "second@final.local").mine());
  }

  @Test
  void anotherCandidateCannotCancelReservation() {
    Long id = slot().id();
    interviews.reserve(id, "candidate@final.local");
    assertEquals(
      403,
      assertThrows(ResponseStatusException.class, () ->
        interviews.release(id, "second@final.local")
      )
        .getStatusCode()
        .value()
    );
    assertTrue(interviews.list("candidate@final.local").get(0).mine());
    assertNull(interviews.list("second@final.local").get(0).candidateEmail());
  }

  @Test
  void cancelledSlotCannotBeReserved() {
    Long id = slot().id();
    interviews.cancel(id, "head@final.local");
    assertEquals(
      409,
      assertThrows(ResponseStatusException.class, () ->
        interviews.reserve(id, "candidate@final.local")
      )
        .getStatusCode()
        .value()
    );
  }

  @Test
  void interviewEndMustFollowStart() {
    assertThrows(IllegalArgumentException.class, () ->
      interviews.create(
        "Invalid",
        LocalDate.now().plusDays(1),
        LocalTime.NOON,
        LocalTime.NOON,
        "Online",
        "head@final.local"
      )
    );
    assertEquals(0, slots.count());
  }

  @Test
  void simultaneousReservationsHaveExactlyOneWinner() throws Exception {
    Long id = slot().id();
    var pool = Executors.newFixedThreadPool(2);
    var start = new CountDownLatch(1);
    try {
      Callable<Boolean> first = () ->
        reserveAfter(start, id, "candidate@final.local");
      Callable<Boolean> second = () ->
        reserveAfter(start, id, "second@final.local");
      var a = pool.submit(first);
      var b = pool.submit(second);
      start.countDown();
      assertNotEquals(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
      assertEquals(1, slots.count());
      assertNotNull(slots.findById(id).orElseThrow().getReservedBy());
    } finally {
      pool.shutdownNow();
    }
  }

  private boolean reserveAfter(
    CountDownLatch start,
    Long id,
    String email
  ) throws Exception {
    start.await();
    try {
      interviews.reserve(id, email);
      return true;
    } catch (ResponseStatusException e) {
      assertEquals(409, e.getStatusCode().value());
      return false;
    }
  }

  @Test
  void expensesUseExactDecimalArithmeticAndPersist() {
    budgets.allocate("WINX", new BigDecimal("1000.00"), "finance@final.local");
    budgets.record(
      "WINX",
      new BigDecimal("125.25"),
      LocalDate.now(),
      "Materials",
      "receipt-001",
      "head@final.local"
    );
    var result = budgets.summary("WINX", "head@final.local");
    assertEquals(0, new BigDecimal("874.75").compareTo(result.remaining()));
    assertEquals(1, expenses.count());
  }

  @Test
  void zeroExpenseIsRejectedWithoutWriting() {
    assertThrows(IllegalArgumentException.class, () ->
      budgets.record(
        "WINX",
        BigDecimal.ZERO,
        LocalDate.now(),
        "Materials",
        "ref",
        "head@final.local"
      )
    );
    assertEquals(0, expenses.count());
  }

  @Test
  void financialAccessIsRestrictedByRoleAndClub() {
    assertThrows(ResponseStatusException.class, () ->
      budgets.summary("WINX", "member@final.local")
    );
    assertThrows(ResponseStatusException.class, () ->
      budgets.summary("WINX", "other@final.local")
    );
    assertThrows(ResponseStatusException.class, () ->
      budgets.allocate("WINX", BigDecimal.TEN, "head@final.local")
    );
  }
}
