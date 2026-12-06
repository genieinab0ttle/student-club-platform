package kz.sdu.clubs.budget;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import kz.sdu.clubs.accounts.*;
import kz.sdu.clubs.clubs.ClubService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class BudgetService {

  private final BudgetRepository budgets;
  private final ExpenseRepository expenses;
  private final AccessPolicy access;
  private final ClubService clubs;

  public BudgetService(
    BudgetRepository budgets,
    ExpenseRepository expenses,
    AccessPolicy access,
    ClubService clubs
  ) {
    this.budgets = budgets;
    this.expenses = expenses;
    this.access = access;
    this.clubs = clubs;
  }

  public record Summary(
    String clubCode,
    String currency,
    BigDecimal allocated,
    BigDecimal spent,
    BigDecimal remaining,
    List<Expense> expenses
  ) {}

  private void authorize(String club, String email) {
    AppUser u = access.require(email, Role.FINANCE_STAFF, Role.CLUB_HEAD);
    if (
      u.getRole() == Role.CLUB_HEAD && !Objects.equals(access.club(u), club)
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "Financial records are restricted to your club"
    );
    clubs.require(club);
  }

  @Transactional(readOnly = true)
  public Summary summary(String club, String email) {
    authorize(club, email);
    List<Expense> rows = expenses.findByClubCodeOrderByExpenseDateDescIdDesc(
      club
    );
    BigDecimal allocated = budgets
      .findById(club)
      .map(ClubBudget::getAllocated)
      .orElse(BigDecimal.ZERO);
    BigDecimal spent = rows
      .stream()
      .map(Expense::getAmount)
      .reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Summary(
      club,
      "KZT",
      allocated,
      spent,
      allocated.subtract(spent),
      rows
    );
  }

  public Summary allocate(String club, BigDecimal amount, String email) {
    access.require(email, Role.FINANCE_STAFF);
    clubs.require(club);
    if (
      amount == null || amount.signum() < 0 || amount.scale() > 2
    ) throw new IllegalArgumentException(
      "Budget must be non-negative, with at most two decimal places"
    );
    ClubBudget b = budgets.findById(club).orElseGet(() -> new ClubBudget(club));
    b.setAllocated(amount);
    budgets.saveAndFlush(b);
    return summary(club, email);
  }

  public Expense record(
    String club,
    BigDecimal amount,
    LocalDate date,
    String description,
    String reference,
    String email
  ) {
    AppUser u = access.require(email, Role.CLUB_HEAD);
    if (
      !Objects.equals(access.club(u), club)
    ) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "You can only record your club's expenses"
    );
    clubs.require(club);
    if (
      amount == null || amount.signum() <= 0 || amount.scale() > 2
    ) throw new IllegalArgumentException(
      "Expense must be positive, with at most two decimal places"
    );
    return expenses.save(
      new Expense(
        club,
        amount,
        date,
        description.trim(),
        reference.trim(),
        email
      )
    );
  }
}
