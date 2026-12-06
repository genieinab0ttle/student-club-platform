package kz.sdu.clubs.events;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationRepository
  extends JpaRepository<EventRegistration, Long>
{
  Optional<EventRegistration> findByMeetingIdAndStudentEmail(
    Long meetingId,
    String email
  );
  List<EventRegistration> findByMeetingIdOrderByRequestedAtAscIdAsc(
    Long meetingId
  );
  List<EventRegistration> findByStudentEmailOrderByRequestedAtDesc(
    String email
  );
}
