package kz.sdu.clubs.meetings.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "meetings")
public class Meeting {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String title;
  private LocalDate date;
  private LocalTime time;
  private LocalTime endTime;
  private String location;
  private String clubCode;
  private String status = "ACTIVE";

  @Enumerated(EnumType.STRING)
  private Audience audience = Audience.CLUB_ONLY;

  private Integer capacity = 20;

  @Version
  private Long version;

  public Meeting() {}

  public Long getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String v) {
    title = v;
  }

  public LocalDate getDate() {
    return date;
  }

  public void setDate(LocalDate v) {
    date = v;
  }

  public LocalTime getTime() {
    return time;
  }

  public void setTime(LocalTime v) {
    time = v;
  }

  public LocalTime getEndTime() {
    return endTime;
  }

  public void setEndTime(LocalTime v) {
    endTime = v;
  }

  public String getLocation() {
    return location;
  }

  public void setLocation(String v) {
    location = v;
  }

  public String getClubCode() {
    return clubCode;
  }

  public void setClubCode(String v) {
    clubCode = v;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String v) {
    status = v;
  }

  public Audience getAudience() {
    return audience == null ? Audience.CLUB_ONLY : audience;
  }

  public void setAudience(Audience value) {
    audience = value;
  }

  public Integer getCapacity() {
    return capacity == null ? 20 : capacity;
  }

  public void setCapacity(Integer value) {
    capacity = value;
  }

  public Long getVersion() {
    return version;
  }
}
