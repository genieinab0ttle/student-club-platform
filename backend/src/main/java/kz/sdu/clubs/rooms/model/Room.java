package kz.sdu.clubs.rooms.model;

import jakarta.persistence.*;

@Entity
@Table(name = "rooms")
public class Room {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String name;

  private Integer capacity = 30;

  protected Room() {}

  public Room(String name) {
    this(name, 30);
  }

  public Room(String name, int capacity) {
    this.name = name;
    this.capacity = capacity;
  }

  public int getCapacity() {
    return capacity == null ? 30 : capacity;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }
}
