package kz.sdu.clubs.announcements;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementRepository
  extends JpaRepository<Announcement, Long>
{
  List<Announcement> findByClubCodeOrderByCreatedAtDesc(String clubCode);
}
