package kz.sdu.clubs.interviews;

import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface InterviewRepository
  extends JpaRepository<InterviewSlot, Long>
{
  List<InterviewSlot> findAllByOrderBySlotDateAscStartTimeAsc();

  List<InterviewSlot> findByMeetingId(Long meetingId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from InterviewSlot s where s.id=:id")
  Optional<InterviewSlot> lockById(Long id);
}
