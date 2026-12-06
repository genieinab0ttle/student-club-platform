> Historical Milestone 4 baseline. For the current branch, see [current architecture](final-architecture.md) and [current business rules](final-review.md).

# Architecture (Milestone 4)

Style: layered **modular monolith** – one React frontend, one Spring Boot backend, one PostgreSQL database.
The backend has three feature modules. Inside each module: Controller → Service → Repository.
Modules call each other only through public services (ADR-001) or Spring events.

| Module | Responsibility | Main classes |
|---|---|---|
| Accounts | Sign-in, roles, club membership | `SecurityConfig`, `AccountService`, `AppUser`, `DemoAccounts` |
| Meetings | Create, edit, cancel, view a club's meetings by date | `MeetingController`, `MeetingService`, `MeetingRepository` |
| Rooms | Room requests, coordinator approve / reject, conflict check | `RoomController`, `RoomService`, `RoomMeetingListener`, `SchedulingLock` |

## Diagrams
- Container diagram: ![Container](architecture/Winx_container_diagram_M4.png)
- Component diagram (room request workflow): ![Component](architecture/Winx_component_diagram_M4.png)
- Deployment diagram: ![Deployment](architecture/Winx_deployment_diagram_M4.png)

Editable `.drawio` sources are in `docs/architecture/`. Older diagrams (M2, M3) are kept for history.

## Architecture changes since Milestone 3

| # | What changed | Why | What influenced it |
|---|---|---|---|
| 1 | New **Accounts** module: sign-in with HTTP Basic, BCrypt, three roles, role checks in the backend | Only approved SDU accounts may use the system, and Members must not change meetings | Requirement: manually approved accounts; quality attribute: security (ADR-003) |
| 2 | **Meetings** extended: end time, edit, cancel (status `CANCELLED` is kept), view by date, club isolation | A club head must manage only their own club's schedule | Requirements: meeting management; security risk: changing another club's meetings |
| 3 | New **Rooms** module: request a room, coordinator approves or rejects, overlap check under a database lock | Two approvals at the same moment could double-book a room | Failure: race condition between concurrent approvals; quality attribute: data integrity (ADR-004) |
| 4 | Meetings → Rooms communication through **Spring events** (`MeetingCancelled`, `MeetingScheduleChanged` → `RoomMeetingListener`) | Cancelling or rescheduling must release the room, but Meetings should not depend on Rooms | Modifiability; module boundaries (ADR-001) |
| 5 | Automated tests use an in-memory **H2** database | The instructor must be able to clone and run the tests without setting up PostgreSQL | Implementation problem: tests depended on a local database |

## Planned (not implemented)
Interview reservations, announcements, budgets and expenses, an admin screen for accounts and rooms, HTTPS public deployment.

## Decisions
- [ADR-001: Feature module boundaries](adr/ADR-001-module-boundaries.md)
- [ADR-002: Meeting repository](adr/ADR-002-meeting-repository.md)
- [ADR-003: Approved-account authentication](adr/ADR-003-approved-account-authentication.md) *(new in M4)*
- [ADR-004: Preventing conflicting room approvals](adr/ADR-004-room-conflicts.md) *(new in M4)*

## Other documents
[Deployment](deployment.md) · [Security plan](security.md) · [Observability plan](observability.md)
