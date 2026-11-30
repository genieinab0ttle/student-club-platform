package kz.sdu.clubs.rooms.model;
import jakarta.persistence.*;
@Entity @Table(name="rooms")
public class Room {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true) private String name;
 protected Room(){}
 public Room(String name){this.name=name;}
 public Long getId(){return id;} public String getName(){return name;}
}
