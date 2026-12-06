package kz.sdu.clubs.meetings.event;

import kz.sdu.clubs.meetings.model.Audience;

public record MeetingCapacityChanging(
  Long meetingId,
  int newCapacity,
  Audience newAudience
) {}
