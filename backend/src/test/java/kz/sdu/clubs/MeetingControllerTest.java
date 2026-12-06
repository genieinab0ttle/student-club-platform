package kz.sdu.clubs;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.meetings.model.Meeting;
import kz.sdu.clubs.meetings.repository.MeetingRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MeetingControllerTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  AppUserRepository users;

  @Autowired
  MeetingRepository meetings;

  @Autowired
  PasswordEncoder encoder;

  @Autowired
  kz.sdu.clubs.rooms.service.RoomService roomService;

  @Autowired
  kz.sdu.clubs.rooms.repository.RoomRepository rooms;

  String head, member, other;

  String auth(String email) {
    return (
      "Basic " +
      Base64.getEncoder().encodeToString(
        (email + ":testPassword123").getBytes(StandardCharsets.UTF_8)
      )
    );
  }

  @BeforeEach
  void setup() {
    users.save(
      new AppUser(
        "head@test.local",
        encoder.encode("testPassword123"),
        "Head",
        Role.CLUB_HEAD,
        "WINX"
      )
    );
    users.save(
      new AppUser(
        "member@test.local",
        encoder.encode("testPassword123"),
        "Member",
        Role.MEMBER,
        "WINX"
      )
    );
    users.save(
      new AppUser(
        "other@test.local",
        encoder.encode("testPassword123"),
        "Other",
        Role.CLUB_HEAD,
        "OTHER"
      )
    );
    users.save(
      new AppUser(
        "coord@test.local",
        encoder.encode("testPassword123"),
        "Coordinator",
        Role.ROOM_COORDINATOR,
        null
      )
    );
    head = auth("head@test.local");
    member = auth("member@test.local");
    other = auth("other@test.local");
  }

  String input(LocalDate date, String end) {
    return """
    {"title":"Team Meeting","date":"%s","time":"14:00","endTime":"%s","location":"h01"}
    """.formatted(date, end);
  }

  long create() throws Exception {
    mvc
      .perform(
        post("/api/meetings")
          .header("Authorization", head)
          .contentType("application/json")
          .content(input(LocalDate.now().plusDays(1), "15:00"))
      )
      .andExpect(status().isCreated());
    return meetings.findByClubCodeOrderByDateAscTimeAsc("WINX").get(0).getId();
  }

  @Test
  void successfulCreationIsStoredAndReturnedByGet() throws Exception {
    long id = create();
    assertNotNull(meetings.findById(id).orElseThrow().getEndTime());
    mvc
      .perform(get("/api/meetings").header("Authorization", member))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(0));
    var request = roomService.submit(
      id,
      rooms.findByName("h01").orElseThrow().getId(),
      "head@test.local"
    );
    roomService.decide(request.id(), true, "coord@test.local");
    mvc
      .perform(get("/api/meetings").header("Authorization", member))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].title").value("Team Meeting"));
  }

  @Test
  void pastDateIsRejected() throws Exception {
    mvc
      .perform(
        post("/api/meetings")
          .header("Authorization", head)
          .contentType("application/json")
          .content(input(LocalDate.now().minusDays(1), "15:00"))
      )
      .andExpect(status().isBadRequest());
  }

  @Test
  void equalStartAndEndIsRejected() throws Exception {
    mvc
      .perform(
        post("/api/meetings")
          .header("Authorization", head)
          .contentType("application/json")
          .content(input(LocalDate.now().plusDays(1), "14:00"))
      )
      .andExpect(status().isBadRequest());
  }

  @Test
  void todayIsAllowed() throws Exception {
    mvc
      .perform(
        post("/api/meetings")
          .header("Authorization", head)
          .contentType("application/json")
          .content(input(LocalDate.now(), "15:00"))
      )
      .andExpect(status().isCreated());
  }

  @Test
  void memberCannotCreate() throws Exception {
    mvc
      .perform(
        post("/api/meetings")
          .header("Authorization", member)
          .contentType("application/json")
          .content(input(LocalDate.now().plusDays(1), "15:00"))
      )
      .andExpect(status().isForbidden());
  }

  @Test
  void otherClubCannotSeeOrChangeMeeting() throws Exception {
    long id = create();
    mvc
      .perform(get("/api/meetings").header("Authorization", other))
      .andExpect(jsonPath("$.length()").value(0));
    mvc
      .perform(
        put("/api/meetings/" + id)
          .header("Authorization", other)
          .contentType("application/json")
          .content(input(LocalDate.now().plusDays(2), "16:00"))
      )
      .andExpect(status().isNotFound());
  }

  @Test
  void repeatedCancellationIsSafe() throws Exception {
    long id = create();
    for (int i = 0; i < 2; i++) mvc
      .perform(
        post("/api/meetings/" + id + "/cancel").header("Authorization", head)
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("CANCELLED"));
    assertEquals(
      1,
      meetings.findByClubCodeOrderByDateAscTimeAsc("WINX").size()
    );
  }

  @Test
  void editingAndDateFilterWork() throws Exception {
    long id = create();
    LocalDate changed = LocalDate.now().plusDays(2);
    mvc
      .perform(
        put("/api/meetings/" + id)
          .header("Authorization", head)
          .contentType("application/json")
          .content(input(changed, "16:00"))
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.endTime").value("16:00:00"));
    mvc
      .perform(
        get("/api/meetings")
          .param("date", changed.plusDays(1).toString())
          .header("Authorization", member)
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void anonymousAccessIsRejected() throws Exception {
    mvc.perform(get("/api/meetings")).andExpect(status().isUnauthorized());
  }
}
