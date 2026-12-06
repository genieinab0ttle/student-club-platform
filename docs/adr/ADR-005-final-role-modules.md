# ADR-005: Extend the modular monolith for the final club workflows

Status: Implemented in review branch; pending team review.

Context: Meetings and room requests already share one Spring Boot application. The original project scope also includes announcements, candidate interviews and basic club financial records.

Decision: Add separate announcements, interviews, budget and event-registration packages inside the same backend. Add candidate, finance and student roles to approved accounts. Keep PostgreSQL, Java, React and the existing history.

Reasons: Shared deployment and authentication fit the small team and short deadline. Module services own business rules; repositories own persistence. Access checks also run on the server.

Alternative considered: Independent microservices. They would add deployment and consistency work without a requirement for independent scaling.

Consequences: One application remains easy to start and test. Modules share process/database availability, and account membership supports one club rather than a many-club membership model. Production authentication needs further review.
