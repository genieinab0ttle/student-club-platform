package kz.sdu.clubs.rooms.service;

import java.time.*;
import java.util.*;
import kz.sdu.clubs.meetings.model.Meeting;
import kz.sdu.clubs.rooms.model.*;
import kz.sdu.clubs.rooms.repository.RoomRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only public boundary of the Rooms module; no dependency back on Meetings services. */
@Service
@Transactional(readOnly = true)
public class RoomApprovalQuery {

  private final RoomRequestRepository requests;

  public RoomApprovalQuery(RoomRequestRepository requests) {
    this.requests = requests;
  }

  public record Approval(
    Long roomId,
    String roomName,
    int roomCapacity,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime
  ) {
    public boolean matches(Meeting m) {
      return (
        "ACTIVE".equals(m.getStatus()) &&
        date.equals(m.getDate()) &&
        startTime.equals(m.getTime()) &&
        endTime.equals(m.getEndTime()) &&
        m.getCapacity() <= roomCapacity
      );
    }
  }

  public Optional<Approval> approved(Long meetingId) {
    return requests
      .findByMeetingIdAndStatusIn(meetingId, List.of(RequestStatus.APPROVED))
      .stream()
      .max(Comparator.comparing(RoomRequest::getId))
      .map(r ->
        new Approval(
          r.getRoom().getId(),
          r.getRoom().getName(),
          r.getRoom().getCapacity(),
          r.getMeetingDate(),
          r.getStartTime(),
          r.getEndTime()
        )
      );
  }

  public boolean isApproved(Meeting meeting) {
    return approved(meeting.getId())
      .filter(a -> a.matches(meeting))
      .isPresent();
  }
}
