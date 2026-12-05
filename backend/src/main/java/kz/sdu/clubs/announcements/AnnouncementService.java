package kz.sdu.clubs.announcements;

import java.util.List;
import kz.sdu.clubs.accounts.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AnnouncementService {

  private final AccessPolicy access;
  private final AnnouncementRepository repository;

  public AnnouncementService(
    AccessPolicy access,
    AnnouncementRepository repository
  ) {
    this.access = access;
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<Announcement> list(String email) {
    AppUser u = access.require(email, Role.CLUB_HEAD, Role.MEMBER);
    return repository.findByClubCodeOrderByCreatedAtDesc(access.club(u));
  }

  public Announcement publish(String title, String body, String email) {
    AppUser u = access.require(email, Role.CLUB_HEAD);
    return repository.save(
      new Announcement(
        access.club(u),
        title.trim(),
        body.trim(),
        u.getDisplayName()
      )
    );
  }
}
