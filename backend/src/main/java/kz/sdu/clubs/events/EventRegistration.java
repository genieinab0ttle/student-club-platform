package kz.sdu.clubs.events;

import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(
  name = "event_registrations",
  uniqueConstraints = @UniqueConstraint(
    name = "uq_event_student",
    columnNames = { "meeting_id", "student_email" }
  )
)
public class EventRegistration {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "meeting_id", nullable = false)
  private Long meetingId;

  @Column(name = "student_email", nullable = false)
  private String studentEmail;

  @Column(nullable = false)
  private String studentName;

  @Column(nullable = false, unique = true)
  private String ticketCode = UUID.randomUUID().toString();

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private RegistrationStatus status;

  @Column(nullable = false)
  private Instant requestedAt = Instant.now();

  @Column(nullable = false)
  private String eventTitle;

  @Column(nullable = false)
  private LocalDate eventDate;

  @Column(nullable = false)
  private LocalTime startTime;

  @Column(nullable = false)
  private LocalTime endTime;

  @Column(nullable = false)
  private String roomName;

  protected EventRegistration() {}

  public EventRegistration(Long meetingId, String email, String name) {
    this.meetingId = meetingId;
    studentEmail = email;
    studentName = name;
  }

  public void snapshot(
    String title,
    LocalDate date,
    LocalTime start,
    LocalTime end,
    String room
  ) {
    eventTitle = title;
    eventDate = date;
    startTime = start;
    endTime = end;
    roomName = room;
    requestedAt = Instant.now();
    ticketCode = UUID.randomUUID().toString();
  }

  public Long getId() {
    return id;
  }

  public Long getMeetingId() {
    return meetingId;
  }

  public String getStudentEmail() {
    return studentEmail;
  }

  public String getStudentName() {
    return studentName;
  }

  public String getTicketCode() {
    return ticketCode;
  }

  public RegistrationStatus getStatus() {
    return status;
  }

  public void setStatus(RegistrationStatus value) {
    status = value;
  }

  public Instant getRequestedAt() {
    return requestedAt;
  }

  public String getEventTitle() {
    return eventTitle;
  }

  public LocalDate getEventDate() {
    return eventDate;
  }

  public LocalTime getStartTime() {
    return startTime;
  }

  public LocalTime getEndTime() {
    return endTime;
  }

  public String getRoomName() {
    return roomName;
  }
}
