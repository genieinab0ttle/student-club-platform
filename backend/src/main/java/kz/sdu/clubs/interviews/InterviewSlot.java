package kz.sdu.clubs.interviews;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "interview_slots")
public class InterviewSlot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String clubCode;
  private String title;
  private LocalDate slotDate;
  private LocalTime startTime;
  private LocalTime endTime;
  private String location;
  private Long meetingId;

  public Long getMeetingId() {
    return meetingId;
  }

  public void setMeetingId(Long value) {
    meetingId = value;
  }

  private String reservedBy;
  private boolean cancelled;

  protected InterviewSlot() {}

  public InterviewSlot(
    String club,
    String title,
    LocalDate date,
    LocalTime start,
    LocalTime end,
    String location
  ) {
    clubCode = club;
    this.title = title;
    slotDate = date;
    startTime = start;
    endTime = end;
    this.location = location;
  }

  public Long getId() {
    return id;
  }

  public String getClubCode() {
    return clubCode;
  }

  public String getTitle() {
    return title;
  }

  public LocalDate getSlotDate() {
    return slotDate;
  }

  public LocalTime getStartTime() {
    return startTime;
  }

  public LocalTime getEndTime() {
    return endTime;
  }

  public String getLocation() {
    return location;
  }

  public String getReservedBy() {
    return reservedBy;
  }

  public void setReservedBy(String value) {
    reservedBy = value;
  }

  public boolean isCancelled() {
    return cancelled;
  }

  public void setCancelled(boolean value) {
    cancelled = value;
  }
}
