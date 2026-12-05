package kz.sdu.clubs.budget;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "club_expenses")
public class Expense {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String clubCode;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  private LocalDate expenseDate;

  @Column(length = 500)
  private String description;

  @Column(length = 200)
  private String receiptReference;

  private String recordedBy;
  private Instant createdAt = Instant.now();

  protected Expense() {}

  public Expense(
    String club,
    BigDecimal amount,
    LocalDate date,
    String description,
    String reference,
    String email
  ) {
    clubCode = club;
    this.amount = amount;
    expenseDate = date;
    this.description = description;
    receiptReference = reference;
    recordedBy = email;
  }

  public Long getId() {
    return id;
  }

  public String getClubCode() {
    return clubCode;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public LocalDate getExpenseDate() {
    return expenseDate;
  }

  public String getDescription() {
    return description;
  }

  public String getReceiptReference() {
    return receiptReference;
  }

  public String getRecordedBy() {
    return recordedBy;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
