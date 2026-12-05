package kz.sdu.clubs.budget;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/budgets/{club}")
public class BudgetController {

  private final BudgetService service;

  public BudgetController(BudgetService service) {
    this.service = service;
  }

  public record Allocation(
    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    BigDecimal amount
  ) {}

  public record Input(
    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Digits(integer = 12, fraction = 2)
    BigDecimal amount,
    @NotNull LocalDate date,
    @NotBlank @Size(max = 500) String description,
    @NotBlank @Size(max = 200) String receiptReference
  ) {}

  @GetMapping
  public BudgetService.Summary summary(@PathVariable String club, Principal p) {
    return service.summary(club, p.getName());
  }

  @PutMapping
  public BudgetService.Summary allocate(
    @PathVariable String club,
    @Valid @RequestBody Allocation i,
    Principal p
  ) {
    return service.allocate(club, i.amount(), p.getName());
  }

  @PostMapping("/expenses")
  @ResponseStatus(HttpStatus.CREATED)
  public Expense expense(
    @PathVariable String club,
    @Valid @RequestBody Input i,
    Principal p
  ) {
    return service.record(
      club,
      i.amount(),
      i.date(),
      i.description(),
      i.receiptReference(),
      p.getName()
    );
  }
}
