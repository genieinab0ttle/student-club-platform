package kz.sdu.clubs.rooms.model;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="room_requests")
public class RoomRequest {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long meetingId;
 @ManyToOne(optional=false) private Room room;
 @Column(nullable=false) private String clubCode;
 @Column(nullable=false) private String meetingTitle;
 @Column(nullable=false) private LocalDate meetingDate;
 @Column(nullable=false) private LocalTime startTime;
 @Column(nullable=false) private LocalTime endTime;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private RequestStatus status=RequestStatus.PENDING;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 private String decidedBy;
 public RoomRequest(){}
 public RoomRequest(Long meetingId,Room room,String clubCode,String title,LocalDate date,LocalTime start,LocalTime end){
  this.meetingId=meetingId;this.room=room;this.clubCode=clubCode;meetingTitle=title;
  meetingDate=date;startTime=start;endTime=end;
 }
 public Long getId(){return id;} public Long getMeetingId(){return meetingId;}
 public Room getRoom(){return room;} public String getClubCode(){return clubCode;}
 public String getMeetingTitle(){return meetingTitle;} public LocalDate getMeetingDate(){return meetingDate;}
 public LocalTime getStartTime(){return startTime;} public LocalTime getEndTime(){return endTime;}
 public RequestStatus getStatus(){return status;} public void setStatus(RequestStatus status){this.status=status;}
 public Instant getCreatedAt(){return createdAt;} public String getDecidedBy(){return decidedBy;}
 public void setDecidedBy(String email){decidedBy=email;}
}
