# Student Club Management Platform

## Team Winx

| Member | Student ID |
|---|---|
| Serik Aliya | 240107066 |
| Kanatkyzy Aruna | 240107021 |
| Arystanbek Bibinur | 240107065 |
| Nuerjuma Ahemeili | 240107120 |

## Purpose
The platform helps SDU clubs manage their activities. Milestone 4 implements one connected workflow:
a **Club Head** signs in, creates a meeting and requests a room; a **Room Coordinator** approves or rejects the request; **Club Members** view their club's schedule.

## Main functionality
- Sign-in with prepared accounts (HTTP Basic, BCrypt) and three roles: Club Head, Club Member, Room Coordinator.
- Meetings: create, edit, cancel, view by date. Title, date, start and end time are required; no past dates; end time must be after start time. Club heads see and change only their own club's meetings.
- Room requests: a Club Head requests a room for their meeting; only a Room Coordinator can approve or reject. Overlapping approvals for the same room are rejected (HTTP 409).
- Cancelling or rescheduling a meeting releases its room reservation.

## Technologies
- Frontend: JavaScript, React, Vite
- Backend: Java 17, Spring Boot, Spring Security, Jakarta Validation, Spring Data JPA
- Database: PostgreSQL 16 (tests: H2 in-memory)
- Tests: JUnit 5, Spring Boot Test, MockMvc
- Build: Maven Wrapper, npm

## Installation and start
Full step-by-step instructions (software, database, environment variables, build, test, start): **[docs/deployment.md](docs/deployment.md)**

Short version:

    createdb -U postgres student_club
    cd backend
    export DB_USERNAME=postgres DB_PASSWORD=your_password DB_URL=jdbc:postgresql://localhost:5432/student_club
    export DEMO_ACCOUNTS_ENABLED=true DEMO_HEAD_PASSWORD=... DEMO_MEMBER_PASSWORD=... DEMO_COORDINATOR_PASSWORD=...
    ./mvnw spring-boot:run
    # second terminal
    cd frontend && npm ci && npm run dev

Open http://localhost:5173. Demo passwords are set through environment variables and are not stored in this repository.

## Run the tests

    cd backend
    ./mvnw clean test          # Windows: .\mvnw.cmd clean test

The tests use an in-memory H2 database, so PostgreSQL is **not** needed to run them.

The suite has 23 tests (`MeetingControllerTest`, `RoomRequestTest`, `MeetingCreatedEventTest`, `StudentClubBackendApplicationTests`). Important behaviour protected:
- Successful meeting creation is saved and returned by GET.
- Validation / business rules: past date, end time equal to start time are rejected; today is allowed (edge case).
- Permissions: anonymous access, Members creating meetings, Club Heads approving rooms and other clubs' access are rejected.
- Resilience: overlapping approvals return 409; two concurrent approvals confirm exactly one; duplicate submission creates one request; repeated cancellation is safe; a database failure does not publish a success event.


## API

| Method | Endpoint | Role |
|---|---|---|
| GET | /api/auth/me | any signed-in user |
| GET | /api/meetings?date= | Club Head, Member |
| POST | /api/meetings | Club Head |
| PUT | /api/meetings/{id} | Club Head |
| POST | /api/meetings/{id}/cancel | Club Head |
| GET | /api/rooms, /api/room-requests | all roles |
| POST | /api/room-requests | Club Head |
| POST | /api/room-requests/{id}/approve, /reject | Room Coordinator |

## Architecture documentation
- [Architecture overview and changes since Milestone 3](docs/architecture.md)
- [Container diagram](docs/architecture/Winx_container_diagram_M4.png) · [Component diagram](docs/architecture/Winx_component_diagram_M4.png) · [Deployment diagram](docs/architecture/Winx_deployment_diagram_M4.png)
- [ADRs](docs/adr/)
- [Deployment](docs/deployment.md) · [Security plan](docs/security.md) · [Observability plan](docs/observability.md)

## Known limitations
- Interview reservations, announcements, budgets and expenses are not implemented yet.
- Local deployment only over HTTP; a public deployment would need HTTPS.
- Credentials are kept in page memory, so refreshing the page requires signing in again.
- Accounts and rooms are prepared data; there is no admin screen to manage them.
- One global scheduling lock: safe for one university, but would limit performance at large scale.

## Team contributions

| Member | Contribution | Repository evidence |
|---|---|---|
| Arystanbek Bibinur | Accounts module: approved accounts, HTTP Basic + BCrypt login, three roles, role-based API access, demo accounts | [PR #4](https://github.com/genieinab0ttle/student-club-platform/pull/4) |
| Kanatkyzy Aruna | Meeting management: end time, edit, cancel, schedule by date, club isolation, meeting events, H2 test setup, meeting tests | [PR #5](https://github.com/genieinab0ttle/student-club-platform/pull/5) |
| Serik Aliya | Rooms module: room requests, coordinator approve / reject, overlap check with database lock, room release on meeting change, 11 room tests; MeetingCreated consumer | [PR #6](https://github.com/genieinab0ttle/student-club-platform/pull/6), [63896ea](https://github.com/genieinab0ttle/student-club-platform/commit/63896ea) |
| Nuerjuma Ahemeili | Architecture documentation: container, component and deployment diagrams (M2–M4), ADR-002, ADR-003, ADR-004, security, observability and deployment docs, README | [PR #2](https://github.com/genieinab0ttle/student-club-platform/pull/2), [PR #7](https://github.com/genieinab0ttle/student-club-platform/pull/7) |

## AI disclosure
AI tools assisted with setup troubleshooting, reviewing implementation and test evidence, and drafting documentation and diagrams.
The team is responsible for verifying the material, making final decisions, and understanding and modifying every submitted part.
