package kz.sdu.clubs.clubs;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ClubService {

  private final ClubRepository repository;

  public ClubService(ClubRepository repository) {
    this.repository = repository;
  }

  public Club require(String code) {
    return repository
      .findById(code)
      .orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found")
      );
  }

  public List<Club> list() {
    return repository
      .findAll()
      .stream()
      .sorted(Comparator.comparing(Club::getName))
      .toList();
  }

  @Transactional
  public void initialize() {
    for (Club c : List.of(
      new Club(
        "WINX",
        "Winx Club",
        "A home for student-led projects, creativity and campus events."
      ),
      new Club(
        "ROBOTICS",
        "Robotics Club",
        "Build, experiment and solve engineering challenges together."
      ),
      new Club(
        "MUSIC",
        "Music Society",
        "Make music, find collaborators and take the stage."
      )
    ))
      if (!repository.existsById(c.getCode())) repository.save(c);
  }
}
