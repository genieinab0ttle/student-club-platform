package kz.sdu.clubs.shared;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service
public class SchedulingLock {
 private final SchedulingGuardRepository repository;
 public SchedulingLock(SchedulingGuardRepository repository){this.repository=repository;}
 @Transactional(propagation=Propagation.MANDATORY)
 public void acquire(){
  repository.lockGuard().orElseThrow(()->new IllegalStateException("Scheduling guard not initialized"));
 }
 @Transactional
 public void initialize(){
  if(!repository.existsById(1L)) repository.saveAndFlush(new SchedulingGuard(1L));
 }
}
