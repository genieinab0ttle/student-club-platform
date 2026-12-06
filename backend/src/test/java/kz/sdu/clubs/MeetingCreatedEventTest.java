package kz.sdu.clubs;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.meetings.confirmation.MeetingCreatedConfirmationConsumer;
import kz.sdu.clubs.meetings.event.*;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.meetings.repository.MeetingRepository;
import kz.sdu.clubs.meetings.service.MeetingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.*;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(OutputCaptureExtension.class)
class MeetingCreatedEventTest {

  @Test
  void databaseFailureDoesNotPublishSuccess() {
    MeetingRepository repo = mock(MeetingRepository.class);
    ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    AccountService accounts = mock(AccountService.class);
    when(accounts.findByEmail("head")).thenReturn(
      new AppUser("head", "hash", "Head", Role.CLUB_HEAD, "WINX")
    );
    when(repo.saveAndFlush(any(Meeting.class))).thenThrow(
      new IllegalStateException("Database unavailable")
    );
    MeetingService service = new MeetingService(
      repo,
      publisher,
      accounts,
      mock(kz.sdu.clubs.shared.SchedulingLock.class),
      mock(kz.sdu.clubs.rooms.service.RoomApprovalQuery.class)
    );
    assertThrows(IllegalStateException.class, () ->
      service.createMeeting(
        new MeetingInput(
          "Test",
          LocalDate.now().plusDays(1),
          LocalTime.of(14, 0),
          LocalTime.of(15, 0),
          "h01"
        ),
        "head"
      )
    );
    verifyNoInteractions(publisher);
  }

  @Test
  void duplicateConfirmationIsLoggedOnlyOnce(CapturedOutput output) {
    var consumer = new MeetingCreatedConfirmationConsumer();
    var event = new MeetingCreated("event-1", 42L, Instant.now(), "Test");
    consumer.handle(event);
    consumer.handle(event);
    assertEquals(
      1,
      output
        .getAll()
        .split("Meeting creation confirmed: id=42, title=Test", -1)
        .length - 1
    );
  }
}
