package kz.sdu.clubs.announcements;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "announcements")
public class Announcement {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String clubCode;

  @Column(length = 150)
  private String title;

  @Column(length = 4000)
  private String body;

  private String author;
  private Instant createdAt;

  protected Announcement() {}

  public Announcement(String club, String title, String body, String author) {
    clubCode = club;
    this.title = title;
    this.body = body;
    this.author = author;
    createdAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public String getClubCode() {
    return clubCode;
  }

  public String getTitle() {
    return title;
  }

  public String getBody() {
    return body;
  }

  public String getAuthor() {
    return author;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
