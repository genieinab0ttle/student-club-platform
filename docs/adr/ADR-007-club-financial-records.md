# ADR-007: Record budgets and expenses without processing payments

Status: Implemented in review branch; pending team review.

Context: The club platform needs a budget summary and expense records, not a payment processor.

Decision: Finance staff set a club's total allocation. The owning club head records positive KZT expenses with date, description and textual receipt reference. Use BigDecimal and decimal database columns; compute remaining allocation minus recorded expenses.

Reasons: Exact decimal arithmetic suits money. Separate roles and club checks restrict access. Textual references keep the implementation within the agreed scope without claiming file storage.

Alternative considered: Floating-point amounts, real payment integration or automatically rejecting overspending. Floating point risks rounding errors; payment integration and an overdraft policy were not established requirements.

Consequences: Negative balances remain visible. No money transfers occur, receipt files are not verified, and audit/history or an expense correction workflow remain future work.
