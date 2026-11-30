package kz.sdu.clubs.rooms.controller;
import kz.sdu.clubs.rooms.service.RoomService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import java.security.Principal;
import java.util.*;
@RestController @RequestMapping("/api")
public class RoomController {
 private final RoomService service;
 public RoomController(RoomService service){this.service=service;}
 public record Input(@NotNull @Positive Long meetingId,@NotNull @Positive Long roomId){}
 @GetMapping("/rooms") public List<RoomService.RoomView> rooms(Principal p){return service.listRooms(p.getName());}
 @GetMapping("/room-requests") public List<RoomService.RequestView> requests(Principal p){return service.listRequests(p.getName());}
 @PostMapping("/room-requests") @ResponseStatus(HttpStatus.CREATED)
 public RoomService.RequestView submit(@Valid @RequestBody Input input,Principal p){
  return service.submit(input.meetingId(),input.roomId(),p.getName());
 }
 @PostMapping("/room-requests/{id}/approve")
 public RoomService.RequestView approve(@PathVariable Long id,Principal p){return service.decide(id,true,p.getName());}
 @PostMapping("/room-requests/{id}/reject")
 public RoomService.RequestView reject(@PathVariable Long id,Principal p){return service.decide(id,false,p.getName());}
 @ExceptionHandler(ResponseStatusException.class)
 public ResponseEntity<Map<String,String>> rejected(ResponseStatusException e){
  return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",e.getReason()==null?"Request rejected":e.getReason()));
 }
 @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public Map<String,String> invalid(IllegalArgumentException e){return Map.of("message",e.getMessage());}
 @ExceptionHandler(MethodArgumentNotValidException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public Map<String,String> validation(){return Map.of("message","Choose a meeting and a room");}
}
