package kz.sdu.clubs.rooms.repository;
import kz.sdu.clubs.rooms.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RoomRepository extends JpaRepository<Room,Long> {
 Optional<Room> findByName(String name);
 List<Room> findAllByOrderByNameAsc();
}
