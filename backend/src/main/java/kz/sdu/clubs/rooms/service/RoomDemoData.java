package kz.sdu.clubs.rooms.service;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
@Component
public class RoomDemoData implements CommandLineRunner {
 private final RoomService service;
 public RoomDemoData(RoomService service){this.service=service;}
 @Override public void run(String... args){service.seedRooms();}
}
