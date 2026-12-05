# Final review architecture

## Containers

```mermaid
flowchart TD
  Users["Club head · member · coordinator · candidate · finance"] --> UI["React / Vite web client"]
  UI -->|"HTTP JSON + explicit credentials, local demo"| API["Spring Boot modular monolith"]
  API -->|"JPA / JDBC"| DB[("PostgreSQL 16")]
```

One deployable backend, not microservices. Role checks happen at the HTTP boundary and service layer; ownership/membership checks happen in services. The browser does not access the database directly.

## Backend components

```mermaid
flowchart TD
  Security["Spring Security · approved accounts"] --> Controllers["REST controllers · validated inputs"]
  Controllers --> Meeting["MeetingService"]
  Controllers --> Rooms["RoomService"]
  Controllers --> ClubModules["Announcements · interviews · budgets"]
  Meeting -->|"Synchronous schedule events"| Rooms
  Rooms -->|"Read active meeting"| Meeting
  Meeting --> Repositories["Module-owned JPA repositories"]
  Rooms --> Repositories
  ClubModules --> Repositories
  Repositories --> DB[("PostgreSQL")]
```

Interviews lock the chosen slot row before reservation/release/cancellation. Rooms use the existing shared scheduling guard to serialize approval and invalidation. Both checks and changes run in a transaction. These prevent check-then-write races; frontend button disabling alone would not protect data.

## Deployment

```mermaid
flowchart TD
  subgraph Laptop["Local review computer"]
    Browser["User browser"] -->|"localhost:5173"| Vite["Vite dev server / React"]
    Vite -->|"/api proxy → localhost:8080"| Spring["Java / Spring Boot"]
    Spring -->|"Normal profile · JDBC port 5433 by default"| PG[("PostgreSQL student_club")]
    Spring -.->|"Alternative demo profile only"| H2[("Temporary H2 demo database")]
  end
```

PostgreSQL and H2 are alternatives, not two simultaneous data stores. H2 is a convenient review/test mode and resets on restart. Persistent local deployment uses PostgreSQL. No external SSO, email, storage or payment service is implemented.

## Changes from the Milestone 4 baseline

| Change | Why | Requirement / quality attribute |
|---|---|---|
| Add candidate and finance roles | Implement planned interview and finance workflows | Authorization and original functional scope |
| Add announcements, interview slots and expenses | Complete the proposed club platform beyond meeting/room workflow | Club communication, recruitment and finance requirements |
| Lock interview slot while reserving | Two requests must not both claim the same slot | Consistency under concurrency |
| Use decimal financial records | Avoid floating-point rounding errors | Correct financial summaries |
| Replace one-screen UI with role navigation | Separate tasks and clarify available permissions | Usability; server remains the authority |
| Isolated demo profile | Review without overwriting existing PostgreSQL records | Reproducibility and safe local review |

See [final-review.md](final-review.md) for rules and limitations and [ADRs](adr/) for decisions. This document describes implemented branch behavior; team approval and production hardening remain separate tasks.
