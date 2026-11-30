package kz.sdu.clubs.meetings.controller;
import kz.sdu.clubs.meetings.model.*;
import kz.sdu.clubs.meetings.service.MeetingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
@RestController
@RequestMapping("/api/meetings")
public class MeetingController {
 private final MeetingService service;
 public MeetingController(MeetingService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)
 public Meeting create(@Valid @RequestBody MeetingInput input,Principal principal){
  return service.createMeeting(input,principal.getName());
 }
 @GetMapping
 public List<Meeting> list(Principal principal,@RequestParam(required=false) LocalDate date){
  return service.getMeetings(principal.getName(),date);
 }
 @PutMapping("/{id}")
 public Meeting update(@PathVariable Long id,@Valid @RequestBody MeetingInput input,Principal principal){
  return service.updateMeeting(id,input,principal.getName());
 }
 @PostMapping("/{id}/cancel")
 public Meeting cancel(@PathVariable Long id,Principal principal){
  return service.cancelMeeting(id,principal.getName());
 }
 @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public Map<String,String> invalid(IllegalArgumentException e){return Map.of("message",e.getMessage());}
 @ExceptionHandler(MethodArgumentNotValidException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 public Map<String,String> validation(MethodArgumentNotValidException e){
  return Map.of("message","Complete all fields. Title and location must be 1–150 characters.");
 }
 @ExceptionHandler(ResponseStatusException.class)
 public org.springframework.http.ResponseEntity<Map<String,String>> access(ResponseStatusException e){
  return org.springframework.http.ResponseEntity.status(e.getStatusCode())
   .body(Map.of("message",e.getReason()==null?"Request rejected":e.getReason()));
 }
 @ExceptionHandler(ObjectOptimisticLockingFailureException.class) @ResponseStatus(HttpStatus.CONFLICT)
 public Map<String,String> conflict(){return Map.of("message","Meeting changed. Refresh and try again.");}
}
