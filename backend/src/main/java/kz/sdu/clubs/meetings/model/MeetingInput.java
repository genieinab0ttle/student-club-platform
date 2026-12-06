package kz.sdu.clubs.meetings.model;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

public record MeetingInput(
  @NotBlank @Size(max = 150) String title,
  @NotNull LocalDate date,
  @NotNull LocalTime time,
  @NotNull LocalTime endTime,
  @NotBlank @Size(max = 150) String location,
  @NotNull Audience audience,
  @NotNull @Min(1) @Max(10000) Integer capacity
) {
  public MeetingInput {
    if (audience == null) audience = Audience.CLUB_ONLY;
    if (capacity == null) capacity = 20;
  }

  public MeetingInput(
    String title,
    LocalDate date,
    LocalTime time,
    LocalTime endTime,
    String location
  ) {
    this(title, date, time, endTime, location, Audience.CLUB_ONLY, 20);
  }
}
