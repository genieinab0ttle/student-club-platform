package kz.sdu.clubs;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.meetings.repository.MeetingRepository;
import kz.sdu.clubs.meetings.service.MeetingService;
import kz.sdu.clubs.rooms.model.*;
import kz.sdu.clubs.rooms.repository.*;
import kz.sdu.clubs.rooms.service.RoomService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
// No enclosing test transaction: concurrent workers must see committed fixtures.
@SpringBootTest @AutoConfigureMockMvc
class RoomRequestTest {
 @Autowired RoomService service;
 @Autowired RoomRequestRepository requests;
 @Autowired RoomRepository rooms;
 @Autowired MeetingService meetings;
 @Autowired MeetingRepository meetingRepository;
 @Autowired AppUserRepository users;
 @Autowired PasswordEncoder encoder;
 @Autowired MockMvc mvc;
 Long roomId;
 private String auth(String email){return "Basic "+Base64.getEncoder().encodeToString(
   (email+":testPassword123").getBytes(StandardCharsets.UTF_8));}
 @BeforeEach void setup(){
  requests.deleteAll();meetingRepository.deleteAll();users.deleteAll();
  users.save(new AppUser("head@tests.local",encoder.encode("testPassword123"),"Head",Role.CLUB_HEAD,"WINX"));
  users.save(new AppUser("member@tests.local",encoder.encode("testPassword123"),"Member",Role.MEMBER,"WINX"));
  users.save(new AppUser("coord@tests.local",encoder.encode("testPassword123"),"Coordinator",Role.ROOM_COORDINATOR,null));
  users.save(new AppUser("other@tests.local",encoder.encode("testPassword123"),"Other",Role.CLUB_HEAD,"OTHER"));
  roomId=rooms.findByName("h01").orElseThrow().getId();
 }
 @AfterEach void cleanup(){requests.deleteAll();meetingRepository.deleteAll();users.deleteAll();}
 private MeetingInput input(String start,String end){return new MeetingInput("Room test",LocalDate.now().plusDays(1),
   LocalTime.parse(start),LocalTime.parse(end),"h01");}
 private Long meeting(String start,String end){return meetings.createMeeting(input(start,end),"head@tests.local").getId();}
 private RoomService.RequestView submit(String start,String end){return service.submit(meeting(start,end),roomId,"head@tests.local");}
 @Test void submitEndpointStoresPendingAndCoordinatorCanReadIt() throws Exception {
  Long id=meeting("14:00","15:00");
  mvc.perform(post("/api/room-requests").header("Authorization",auth("head@tests.local"))
    .contentType("application/json").content("{\"meetingId\":"+id+",\"roomId\":"+roomId+"}"))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"));
  assertEquals(1,requests.count());
  assertTrue(requests.findByRoomIdAndStatus(roomId,RequestStatus.APPROVED).isEmpty());
  mvc.perform(get("/api/room-requests").header("Authorization",auth("coord@tests.local")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
 }
 @Test void overlappingApprovalReturnsConflict() throws Exception {
  var first=submit("14:00","15:00");var second=submit("14:30","15:30");
  mvc.perform(post("/api/room-requests/"+first.id()+"/approve").header("Authorization",auth("coord@tests.local")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
  mvc.perform(post("/api/room-requests/"+second.id()+"/approve").header("Authorization",auth("coord@tests.local")))
    .andExpect(status().isConflict());
  assertEquals(1,requests.findByRoomIdAndStatus(roomId,RequestStatus.APPROVED).size());
 }
 @Test void adjacentTimesCanBothBeApproved(){
  var a=submit("14:00","15:00");var b=submit("15:00","16:00");
  service.decide(a.id(),true,"coord@tests.local");service.decide(b.id(),true,"coord@tests.local");
  assertEquals(2,requests.findByRoomIdAndStatus(roomId,RequestStatus.APPROVED).size());
 }
 @Test void rejectedRequestDoesNotReserveRoom(){
  var a=submit("14:00","15:00");var b=submit("14:00","15:00");
  assertEquals(RequestStatus.REJECTED,service.decide(a.id(),false,"coord@tests.local").status());
  assertEquals(RequestStatus.APPROVED,service.decide(b.id(),true,"coord@tests.local").status());
 }
 @Test void duplicateSubmissionCreatesOneRequest(){
  Long id=meeting("14:00","15:00");service.submit(id,roomId,"head@tests.local");
  var e=assertThrows(ResponseStatusException.class,()->service.submit(id,roomId,"head@tests.local"));
  assertEquals(409,e.getStatusCode().value());assertEquals(1,requests.count());
 }
 @Test void headCannotApprove() throws Exception {
  var r=submit("14:00","15:00");
  mvc.perform(post("/api/room-requests/"+r.id()+"/approve").header("Authorization",auth("head@tests.local")))
    .andExpect(status().isForbidden());
 }
 @Test void memberCannotSubmit() throws Exception {
  Long id=meeting("14:00","15:00");
  mvc.perform(post("/api/room-requests").header("Authorization",auth("member@tests.local"))
    .contentType("application/json").content("{\"meetingId\":"+id+",\"roomId\":"+roomId+"}"))
    .andExpect(status().isForbidden());
 }
 @Test void cancellationReleasesApprovedRoom(){
  var a=submit("14:00","15:00");service.decide(a.id(),true,"coord@tests.local");
  meetings.cancelMeeting(a.meetingId(),"head@tests.local");
  assertEquals(RequestStatus.CANCELLED,requests.findById(a.id()).orElseThrow().getStatus());
  var b=submit("14:00","15:00");assertEquals(RequestStatus.APPROVED,service.decide(b.id(),true,"coord@tests.local").status());
 }
 @Test void changedTimeInvalidatesApprovalAndAllowsNewRequest(){
  var a=submit("14:00","15:00");service.decide(a.id(),true,"coord@tests.local");
  meetings.updateMeeting(a.meetingId(),input("16:00","17:00"),"head@tests.local");
  assertEquals(RequestStatus.INVALIDATED,requests.findById(a.id()).orElseThrow().getStatus());
  assertThrows(ResponseStatusException.class,()->service.decide(a.id(),true,"coord@tests.local"));
  assertEquals(RequestStatus.PENDING,service.submit(a.meetingId(),roomId,"head@tests.local").status());
 }
 @Test void otherClubCannotSubmitForOrReadOurMeeting(){
  var a=submit("14:00","15:00");
  assertTrue(service.listRequests("other@tests.local").isEmpty());
  var e=assertThrows(ResponseStatusException.class,()->service.submit(a.meetingId(),roomId,"other@tests.local"));
  assertEquals(404,e.getStatusCode().value());
 }
 @Test void concurrentApprovalsConfirmExactlyOne() throws Exception {
  var a=submit("14:00","15:00");var b=submit("14:30","15:30");
  ExecutorService executor=Executors.newFixedThreadPool(2);
  CountDownLatch start=new CountDownLatch(1);
  try {
   List<Future<Integer>> results=new ArrayList<>();
   for(Long id:List.of(a.id(),b.id())) results.add(executor.submit(()->{
    start.await();
    try{service.decide(id,true,"coord@tests.local");return 200;}
    catch(ResponseStatusException e){return e.getStatusCode().value();}
   }));
   start.countDown();List<Integer> codes=new ArrayList<>();
   for(Future<Integer> result:results) codes.add(result.get(20,TimeUnit.SECONDS));
   Collections.sort(codes);assertEquals(List.of(200,409),codes);
   assertEquals(1,requests.findByRoomIdAndStatus(roomId,RequestStatus.APPROVED).size());
  } finally {executor.shutdownNow();assertTrue(executor.awaitTermination(10,TimeUnit.SECONDS));}
 }
}
