package kz.sdu.clubs.budget;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "club_budgets")
public class ClubBudget {

  @Id
  private String clubCode;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal allocated = BigDecimal.ZERO;

  protected ClubBudget() {}

  public ClubBudget(String clubCode) {
    this.clubCode = clubCode;
  }

  public String getClubCode() {
    return clubCode;
  }

  public BigDecimal getAllocated() {
    return allocated;
  }

  public void setAllocated(BigDecimal value) {
    allocated = value;
  }
}
