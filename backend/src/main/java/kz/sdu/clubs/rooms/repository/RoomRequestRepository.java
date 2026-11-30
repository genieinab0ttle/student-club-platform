package kz.sdu.clubs.rooms.repository;
import kz.sdu.clubs.rooms.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RoomRequestRepository extends JpaRepository<RoomRequest,Long> {
 List<RoomRequest> findAllByOrderByIdDesc();
 List<RoomRequest> findByClubCodeOrderByIdDesc(String clubCode);
 List<RoomRequest> findByMeetingIdAndStatusIn(Long meetingId,Collection<RequestStatus> statuses);
 List<RoomRequest> findByRoomIdAndStatus(Long roomId,RequestStatus status);
}
