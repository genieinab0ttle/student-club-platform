package kz.sdu.clubs;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.events.*;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.meetings.repository.MeetingRepository;
import kz.sdu.clubs.meetings.service.MeetingService;
import kz.sdu.clubs.rooms.model.RequestStatus;
import kz.sdu.clubs.rooms.repository.*;
import kz.sdu.clubs.rooms.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@AutoConfigureMockMvc
class EventRegistrationTest {

  @Autowired
  kz.sdu.clubs.interviews.InterviewService interviews;

  @Autowired
  kz.sdu.clubs.interviews.InterviewRepository interviewRows;

  @Autowired
  EventService events;

  @Autowired
  MeetingService meetings;

  @Autowired
  RoomService rooms;

  @Autowired
  RegistrationRepository registrations;

  @Autowired
  MeetingRepository meetingRows;

  @Autowired
  RoomRequestRepository requests;

  @Autowired
  RoomRepository roomRows;

  @Autowired
  AppUserRepository users;

  @Autowired
  PasswordEncoder encoder;

  @Autowired
  MockMvc mvc;

  Long roomId;
  static String hash;

  String email(String name) {
    return name + "@events.local";
  }

  String auth(String name) {
    return (
      "Basic " +
      Base64.getEncoder().encodeToString(
        (email(name) + ":testPassword123").getBytes(
          java.nio.charset.StandardCharsets.UTF_8
        )
      )
    );
  }

  @BeforeEach
  void setup() {
    cleanup();
    if (hash == null) hash = encoder.encode("testPassword123");
    for (String name : List.of("student", "second", "third"))
      users.save(new AppUser(email(name), hash, name, Role.STUDENT, null));
    users.save(
      new AppUser(email("head"), hash, "Head", Role.CLUB_HEAD, "WINX")
    );
    users.save(
      new AppUser(email("member"), hash, "Member", Role.MEMBER, "WINX")
    );
    users.save(
      new AppUser(
        email("other"),
        hash,
        "Other head",
        Role.CLUB_HEAD,
        "ROBOTICS"
      )
    );
    users.save(
      new AppUser(
        email("othermember"),
        hash,
        "Other member",
        Role.MEMBER,
        "ROBOTICS"
      )
    );
    users.save(
      new AppUser(
        email("coord"),
        hash,
        "Coordinator",
        Role.ROOM_COORDINATOR,
        null
      )
    );
    roomId = roomRows.findByName("h01").orElseThrow().getId();
  }

  @AfterEach
  void cleanup() {
    registrations.deleteAll();
    interviewRows.deleteAll();
    requests.deleteAll();
    meetingRows.deleteAll();
    for (String name : List.of(
      "student",
      "second",
      "third",
      "head",
      "member",
      "other",
      "othermember",
      "coord"
    ))
      users.findByEmail(email(name)).ifPresent(users::delete);
  }

  MeetingInput input(int capacity, Audience audience) {
    return new MeetingInput(
      "Student workshop",
      LocalDate.now().plusDays(3),
      LocalTime.of(14, 0),
      LocalTime.of(15, 0),
      "h01",
      audience,
      capacity
    );
  }

  Long pending(int capacity, Audience audience) {
    return rooms
      .createAndRequest(input(capacity, audience), roomId, email("head"))
      .getId();
  }

  Long approved(int capacity, Audience audience) {
    Long id = pending(capacity, audience);
    approve(id);
    return id;
  }

  void approve(Long id) {
    var r = requests
      .findByMeetingIdAndStatusIn(id, List.of(RequestStatus.PENDING))
      .get(0);
    rooms.decide(r.getId(), true, email("coord"));
  }

  EventRegistration row(Long id, String name) {
    return registrations
      .findByMeetingIdAndStudentEmail(id, email(name))
      .orElseThrow();
  }

  @Test
  void pendingEventIsHiddenFromMembersAndStudentsAndCannotBeReserved() {
    Long id = pending(2, Audience.PUBLIC);
    assertEquals(1, meetings.getMeetings(email("head"), null).size());
    assertTrue(meetings.getMeetings(email("member"), null).isEmpty());
    assertTrue(events.available(email("student")).isEmpty());
    assertEquals(
      409,
      assertThrows(ResponseStatusException.class, () ->
        events.register(id, email("student"))
      )
        .getStatusCode()
        .value()
    );
    assertEquals(0, registrations.count());
  }

  @Test
  void approvalPublishesPublicEventWithConfirmedRoom() throws Exception {
    Long id = approved(2, Audience.PUBLIC);
    assertEquals(1, meetings.getMeetings(email("member"), null).size());
    mvc
      .perform(get("/api/events").header("Authorization", auth("student")))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].id").value(id))
      .andExpect(jsonPath("$[0].confirmedRoom").value("h01"))
      .andExpect(jsonPath("$[0].capacity").value(2));
  }

  @Test
  void privateMeetingIsAvailableOnlyToOwnClub() {
    Long id = approved(2, Audience.CLUB_ONLY);
    assertEquals(1, events.available(email("member")).size());
    assertTrue(events.available(email("student")).isEmpty());
    assertTrue(events.available(email("othermember")).isEmpty());
    assertEquals(
      404,
      assertThrows(ResponseStatusException.class, () ->
        events.register(id, email("student"))
      )
        .getStatusCode()
        .value()
    );
    assertEquals(
      RegistrationStatus.CONFIRMED,
      events.register(id, email("member")).status()
    );
  }

  @Test
  void duplicateRegistrationDoesNotTakeAnotherPlace() {
    Long id = approved(2, Audience.PUBLIC);
    var a = events.register(id, email("student"));
    var b = events.register(id, email("student"));
    assertEquals(a, b);
    assertEquals(1, registrations.count());
    assertEquals(1, events.available(email("student")).get(0).availableSeats());
  }

  @Test
  void fullEventRejectsFurtherRegistrationWithoutWriting() {
    Long id = approved(1, Audience.PUBLIC);
    events.register(id, email("student"));
    assertEquals(
      409,
      assertThrows(ResponseStatusException.class, () ->
        events.register(id, email("second"))
      )
        .getStatusCode()
        .value()
    );
    assertEquals(1, registrations.count());
    assertEquals(0, events.available(email("second")).get(0).availableSeats());
  }

  @Test
  void cancellationReopensAPlaceAndRepeatedCancellationIsSafe() {
    Long id = approved(1, Audience.PUBLIC);
    events.register(id, email("student"));
    events.cancel(id, email("student"));
    events.cancel(id, email("student"));
    assertEquals(1, events.available(email("second")).get(0).availableSeats());
    assertEquals(
      RegistrationStatus.CONFIRMED,
      events.register(id, email("second")).status()
    );
    assertEquals(RegistrationStatus.CANCELLED, row(id, "student").getStatus());
    assertEquals(0, events.available(email("third")).get(0).availableSeats());
  }

  @Test
  void studentCannotCancelAnotherStudentsPlace() {
    Long id = approved(1, Audience.PUBLIC);
    events.register(id, email("student"));
    assertEquals(
      404,
      assertThrows(ResponseStatusException.class, () ->
        events.cancel(id, email("second"))
      )
        .getStatusCode()
        .value()
    );
    assertEquals(RegistrationStatus.CONFIRMED, row(id, "student").getStatus());
  }

  @Test
  void concurrentRegistrationsHaveExactlyOneWinner() throws Exception {
    Long id = approved(1, Audience.PUBLIC);
    var pool = Executors.newFixedThreadPool(2);
    var start = new CountDownLatch(1);
    try {
      var a = pool.submit(() -> {
        start.await();
        try {
          events.register(id, email("student"));
          return true;
        } catch (ResponseStatusException e) {
          assertEquals(409, e.getStatusCode().value());
          return false;
        }
      });
      var b = pool.submit(() -> {
        start.await();
        try {
          events.register(id, email("second"));
          return true;
        } catch (ResponseStatusException e) {
          assertEquals(409, e.getStatusCode().value());
          return false;
        }
      });
      start.countDown();
      assertNotEquals(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
      assertEquals(1, registrations.count());
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void concurrentDuplicateRequestCreatesOneRegistration() throws Exception {
    Long id = approved(2, Audience.PUBLIC);
    var pool = Executors.newFixedThreadPool(2);
    var start = new CountDownLatch(1);
    try {
      var a = pool.submit(() -> {
        start.await();
        return events.register(id, email("student"));
      });
      var b = pool.submit(() -> {
        start.await();
        return events.register(id, email("student"));
      });
      start.countDown();
      assertEquals(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
      assertEquals(1, registrations.count());
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void organizerCancellationClosesRegistrationsAndHidesEvent() {
    Long id = approved(2, Audience.PUBLIC);
    events.register(id, email("student"));
    events.register(id, email("second"));
    meetings.cancelMeeting(id, email("head"));
    assertTrue(events.available(email("student")).isEmpty());
    assertTrue(meetings.getMeetings(email("member"), null).isEmpty());
    assertEquals(
      RegistrationStatus.CANCELLED_BY_ORGANIZER,
      row(id, "student").getStatus()
    );
    assertEquals(
      RegistrationStatus.CANCELLED_BY_ORGANIZER,
      row(id, "second").getStatus()
    );
    assertEquals(
      RegistrationStatus.CANCELLED_BY_ORGANIZER,
      events.mine(email("student")).get(0).status()
    );
  }

  @Test
  void reschedulingRequiresNewApprovalAndCancelsOldReservations() {
    Long id = approved(2, Audience.PUBLIC);
    events.register(id, email("student"));
    var old = input(2, Audience.PUBLIC);
    rooms.updateAndRequest(
      id,
      new MeetingInput(
        old.title(),
        old.date().plusDays(1),
        old.time(),
        old.endTime(),
        old.location(),
        old.audience(),
        old.capacity()
      ),
      roomId,
      email("head")
    );
    assertTrue(events.available(email("student")).isEmpty());
    assertEquals(
      RegistrationStatus.CANCELLED_BY_ORGANIZER,
      row(id, "student").getStatus()
    );
    assertEquals(
      1,
      requests
        .findByMeetingIdAndStatusIn(id, List.of(RequestStatus.PENDING))
        .size()
    );
    approve(id);
    assertEquals(
      RegistrationStatus.CONFIRMED,
      events.register(id, email("student")).status()
    );
    assertEquals(1, registrations.count());
  }

  @Test
  void selectedRoomCannotBeTreatedAsApprovalAndOversizeRequestRollsBack() {
    assertThrows(IllegalArgumentException.class, () ->
      pending(31, Audience.PUBLIC)
    );
    assertEquals(0, meetingRows.count());
    assertEquals(0, requests.count());
  }

  @Test
  void capacityCannotBeReducedBelowConfirmedReservations() {
    Long id = approved(2, Audience.PUBLIC);
    events.register(id, email("student"));
    events.register(id, email("second"));
    assertEquals(
      409,
      assertThrows(ResponseStatusException.class, () ->
        rooms.updateAndRequest(
          id,
          input(1, Audience.PUBLIC),
          roomId,
          email("head")
        )
      )
        .getStatusCode()
        .value()
    );
    assertEquals(2, meetingRows.findById(id).orElseThrow().getCapacity());
    assertEquals(
      2,
      events.available(email("student")).get(0).registeredCount()
    );
  }

  @Test
  void increasingCapacityAllowsAnotherStudentToRegister() {
    Long id = approved(1, Audience.PUBLIC);
    events.register(id, email("student"));
    assertThrows(ResponseStatusException.class, () ->
      events.register(id, email("second"))
    );
    rooms.updateAndRequest(
      id,
      input(2, Audience.PUBLIC),
      roomId,
      email("head")
    );
    assertEquals(
      RegistrationStatus.CONFIRMED,
      events.register(id, email("second")).status()
    );
    assertEquals(0, events.available(email("student")).get(0).availableSeats());
  }

  @Test
  void changingAudienceWithActiveReservationsIsRejected() {
    Long id = approved(2, Audience.PUBLIC);
    events.register(id, email("student"));
    assertEquals(
      409,
      assertThrows(ResponseStatusException.class, () ->
        rooms.updateAndRequest(
          id,
          input(2, Audience.CLUB_ONLY),
          roomId,
          email("head")
        )
      )
        .getStatusCode()
        .value()
    );
    assertEquals(
      Audience.PUBLIC,
      meetingRows.findById(id).orElseThrow().getAudience()
    );
  }

  @Test
  void participantListIsVisibleOnlyToOwningHead() throws Exception {
    Long id = approved(2, Audience.PUBLIC);
    events.register(id, email("student"));
    mvc
      .perform(
        get("/api/events/" + id + "/participants").header(
          "Authorization",
          auth("head")
        )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].email").value(email("student")));
    mvc
      .perform(
        get("/api/events/" + id + "/participants").header(
          "Authorization",
          auth("student")
        )
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        get("/api/events/" + id + "/participants").header(
          "Authorization",
          auth("other")
        )
      )
      .andExpect(status().isNotFound());
  }

  @Test
  void studentCannotApproveRoomOrCreateMeetingAndAnonymousCannotListEvents() throws Exception {
    Long id = pending(2, Audience.PUBLIC);
    Long requestId = requests
      .findByMeetingIdAndStatusIn(id, List.of(RequestStatus.PENDING))
      .get(0)
      .getId();
    mvc
      .perform(
        post("/api/room-requests/" + requestId + "/approve").header(
          "Authorization",
          auth("student")
        )
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        post("/api/meetings")
          .header("Authorization", auth("student"))
          .contentType("application/json")
          .content("{}")
      )
      .andExpect(status().isForbidden());
    mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
  }

  @Test
  void memberCannotReadPendingRoomRequests() {
    pending(2, Audience.CLUB_ONLY);
    assertTrue(rooms.listRequests(email("member")).isEmpty());
    assertEquals(1, rooms.listRequests(email("head")).size());
  }

  @Test
  void physicalInterviewCannotUseAnUnapprovedRoom() {
    Long id = pending(5, Audience.CLUB_ONLY);
    var m = input(5, Audience.CLUB_ONLY);
    assertThrows(ResponseStatusException.class, () ->
      interviews.create(
        "Interview",
        m.date(),
        LocalTime.of(14, 0),
        LocalTime.of(14, 30),
        "Room",
        id,
        email("head")
      )
    );
    assertThrows(IllegalArgumentException.class, () ->
      interviews.create(
        "Interview",
        m.date(),
        LocalTime.of(14, 0),
        LocalTime.of(14, 30),
        "h01",
        email("head")
      )
    );
    assertEquals(0, interviewRows.count());
  }

  @Test
  void physicalInterviewFitsApprovedBookingAndUsesItsConfirmedRoom() {
    Long id = approved(5, Audience.CLUB_ONLY);
    var m = input(5, Audience.CLUB_ONLY);
    var slot = interviews.create(
      "Interview",
      m.date(),
      LocalTime.of(14, 0),
      LocalTime.of(14, 30),
      "ignored",
      id,
      email("head")
    );
    assertEquals("h01", slot.location());
    assertEquals(
      id,
      interviewRows.findById(slot.id()).orElseThrow().getMeetingId()
    );
    assertThrows(IllegalArgumentException.class, () ->
      interviews.create(
        "Outside",
        m.date(),
        LocalTime.of(15, 0),
        LocalTime.of(15, 30),
        "ignored",
        id,
        email("head")
      )
    );
    assertThrows(ResponseStatusException.class, () ->
      interviews.create(
        "Overlap",
        m.date(),
        LocalTime.of(14, 15),
        LocalTime.of(14, 45),
        "ignored",
        id,
        email("head")
      )
    );
  }

  @Test
  void changingApprovedBookingCancelsLinkedInterviewSlots() {
    Long id = approved(5, Audience.CLUB_ONLY);
    var m = input(5, Audience.CLUB_ONLY);
    var slot = interviews.create(
      "Interview",
      m.date(),
      LocalTime.of(14, 0),
      LocalTime.of(14, 30),
      "ignored",
      id,
      email("head")
    );
    meetings.cancelMeeting(id, email("head"));
    assertTrue(interviewRows.findById(slot.id()).orElseThrow().isCancelled());
  }

  @Test
  void anotherClubCannotUseOurApprovedRoomForInterview() {
    Long id = approved(5, Audience.CLUB_ONLY);
    var m = input(5, Audience.CLUB_ONLY);
    assertEquals(
      404,
      assertThrows(ResponseStatusException.class, () ->
        interviews.create(
          "Not ours",
          m.date(),
          LocalTime.of(14, 0),
          LocalTime.of(14, 30),
          "ignored",
          id,
          email("other")
        )
      )
        .getStatusCode()
        .value()
    );
  }

  @Test
  void completeHttpFlowRequiresApprovalAndEnforcesCapacity() throws Exception {
    String payload =
      "{\"title\":\"API public event\",\"date\":\"" +
      LocalDate.now().plusDays(3) +
      "\",\"time\":\"14:00\",\"endTime\":\"15:00\",\"roomId\":" +
      roomId +
      ",\"audience\":\"PUBLIC\",\"capacity\":1}";
    mvc
      .perform(
        post("/api/room-requests/meetings")
          .header("Authorization", auth("head"))
          .contentType("application/json")
          .content(payload)
      )
      .andExpect(status().isCreated());
    Long id = meetingRows
      .findByClubCodeOrderByDateAscTimeAsc("WINX")
      .get(0)
      .getId();
    mvc
      .perform(get("/api/events").header("Authorization", auth("student")))
      .andExpect(jsonPath("$.length()").value(0));
    Long requestId = requests
      .findByMeetingIdAndStatusIn(id, List.of(RequestStatus.PENDING))
      .get(0)
      .getId();
    mvc
      .perform(
        post("/api/room-requests/" + requestId + "/approve").header(
          "Authorization",
          auth("coord")
        )
      )
      .andExpect(status().isOk());
    mvc
      .perform(
        post("/api/events/" + id + "/register").header(
          "Authorization",
          auth("student")
        )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("CONFIRMED"))
      .andExpect(jsonPath("$.ticketCode").doesNotExist());
    mvc
      .perform(
        post("/api/events/" + id + "/register").header(
          "Authorization",
          auth("second")
        )
      )
      .andExpect(status().isConflict());
    mvc
      .perform(
        post("/api/events/" + id + "/cancel").header(
          "Authorization",
          auth("student")
        )
      )
      .andExpect(status().isOk());
    mvc
      .perform(
        post("/api/events/" + id + "/register").header(
          "Authorization",
          auth("second")
        )
      )
      .andExpect(status().isOk());
    mvc
      .perform(
        get("/api/events/my-registrations").header(
          "Authorization",
          auth("second")
        )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
  }

  @Test
  void invalidCapacityIsRejectedAtTheApiWithoutSaving() throws Exception {
    String payload =
      "{\"title\":\"Invalid\",\"date\":\"" +
      LocalDate.now().plusDays(3) +
      "\",\"time\":\"14:00\",\"endTime\":\"15:00\",\"roomId\":" +
      roomId +
      ",\"audience\":\"PUBLIC\",\"capacity\":0}";
    mvc
      .perform(
        post("/api/room-requests/meetings")
          .header("Authorization", auth("head"))
          .contentType("application/json")
          .content(payload)
      )
      .andExpect(status().isBadRequest());
    assertEquals(0, meetingRows.count());
    assertEquals(0, requests.count());
  }

  @Test
  void coordinatorApprovalDefinesTheActualRoom() {
    var input = input(2, Audience.PUBLIC);
    Long id = meetings
      .createMeeting(
        new MeetingInput(
          input.title(),
          input.date(),
          input.time(),
          input.endTime(),
          "Not a confirmed room",
          Audience.PUBLIC,
          2
        ),
        email("head")
      )
      .getId();
    Long g108 = roomRows.findByName("g108").orElseThrow().getId();
    rooms.submit(id, g108, email("head"));
    approve(id);
    assertEquals(
      "g108",
      events.available(email("student")).get(0).confirmedRoom()
    );
    assertEquals(
      "g108",
      meetings.getMeetings(email("member"), null).get(0).getLocation()
    );
  }
}
