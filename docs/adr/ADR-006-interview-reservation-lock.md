# ADR-006: Protect interview reservations with a database row lock

Status: Implemented in review branch; pending team review.

Context: Two candidates can choose the same free slot before either request finishes.

Decision: Load the slot using a pessimistic write lock inside a transaction before reserving, releasing or cancelling it. Repeating an existing reservation by the same candidate succeeds without creating another effect. Competing candidates receive HTTP 409.

Reasons: The availability check and write must be protected together. The database coordinates concurrent backend requests. The reservation is stored directly on the slot, so it cannot hold two candidate identifiers.

Alternative considered: Frontend-only disabled buttons or an unprotected read-then-save. Neither prevents concurrent clients from racing.

Consequences: Requests for one slot briefly serialize and need a working database. H2 concurrency tests provide regression evidence, but PostgreSQL behavior must also be checked for deployment. A future reservation history would need a separate model and uniqueness constraint.
