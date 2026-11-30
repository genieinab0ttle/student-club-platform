package kz.sdu.clubs.rooms.service;
import kz.sdu.clubs.meetings.event.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
@Component
public class RoomMeetingListener {
 private final RoomService rooms;
 public RoomMeetingListener(RoomService rooms){this.rooms=rooms;}
 @EventListener public void cancelled(MeetingCancelled e){rooms.invalidateMeeting(e.meetingId(),true);}
 @EventListener public void changed(MeetingScheduleChanged e){rooms.invalidateMeeting(e.meetingId(),false);}
}
