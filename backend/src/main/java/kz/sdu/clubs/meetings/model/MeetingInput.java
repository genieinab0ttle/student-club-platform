package kz.sdu.clubs.meetings.model;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;
public record MeetingInput(
 @NotBlank @Size(max=150) String title,
 @NotNull LocalDate date,
 @NotNull LocalTime time,
 @NotNull LocalTime endTime,
 @NotBlank @Size(max=150) String location
) {}
