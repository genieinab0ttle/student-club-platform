package kz.sdu.clubs.budget;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<ClubBudget, String> {}
