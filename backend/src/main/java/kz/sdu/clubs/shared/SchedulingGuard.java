package kz.sdu.clubs.shared;
import jakarta.persistence.*;
@Entity @Table(name="scheduling_guard")
public class SchedulingGuard {
 @Id private Long id;
 protected SchedulingGuard() {}
 public SchedulingGuard(Long id){this.id=id;}
 public Long getId(){return id;}
}
