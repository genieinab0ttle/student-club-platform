package kz.sdu.clubs.shared;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface SchedulingGuardRepository extends JpaRepository<SchedulingGuard,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select g from SchedulingGuard g where g.id=1")
 Optional<SchedulingGuard> lockGuard();
}
