package kz.sdu.clubs.clubs;

import jakarta.persistence.*;

@Entity
@Table(name = "clubs")
public class Club {

  @Id
  private String code;

  @Column(nullable = false)
  private String name;

  @Column(length = 500)
  private String description;

  protected Club() {}

  public Club(String code, String name, String description) {
    this.code = code;
    this.name = name;
    this.description = description;
  }

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }
}
