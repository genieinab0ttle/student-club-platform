# Final review architecture

## Containers

```mermaid
flowchart TD
  Users["Club head · member · coordinator · student · finance"] --> UI["React / Vite web client"]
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
  Controllers --> ClubModules["Announcements · interviews · budgets · event registrations"]
  Meeting -->|"Synchronous schedule events"| Rooms
  Rooms -->|"Read active meeting"| Meeting
  Meeting --> Repositories["Module-owned JPA repositories"]
  Rooms --> Repositories
  ClubModules --> Repositories
  Repositories --> DB[("PostgreSQL")]
```

Interviews lock the chosen slot row before reservation/release/cancellation; physical slots refer to an approved room booking. Event registration and cancellation use the shared scheduling guard, together with room approval and rescheduling, to protect capacity and visibility. Event/student uniqueness prevents duplicate registration rows. Full events reject additional registration; no ticket code or waiting list is used. Rooms use the existing shared scheduling guard to serialize approval and invalidation. Both checks and changes run in a transaction. These prevent check-then-write races; frontend button disabling alone would not protect data.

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
| Add student and finance roles | Implement planned interview and finance workflows | Authorization and original functional scope |
| Add announcements, interview slots, expenses and event reservations | Complete the proposed club platform beyond meeting/room workflow | Club communication, recruitment and finance requirements |
| Lock interview slot while reserving | Two requests must not both claim the same slot | Consistency under concurrency |
| Use decimal financial records | Avoid floating-point rounding errors | Correct financial summaries |
| Replace one-screen UI with role navigation | Separate tasks and clarify available permissions | Usability; server remains the authority |
| Isolated demo profile | Review without overwriting existing PostgreSQL records | Reproducibility and safe local review |

See [final-review.md](final-review.md) for rules and limitations and [ADRs](adr/) for decisions. This document describes implemented branch behavior; team approval and production hardening remain separate tasks.

## Approval and publication revision

A meeting carries audience (PUBLIC / CLUB_ONLY) and capacity. RoomApprovalQuery is the read-only boundary used by Meetings and Events to check approved bookings; it does not depend on MeetingService, avoiding a constructor cycle. Events orchestrates public/member visibility, registration, capacity enforcement, cancellation and private rosters. Normal Spring event listeners close event registrations and linked physical interviews on cancellation/rescheduling in the same transaction. A public event is published by approval; no background publisher or broker is claimed. See ADR-008.
