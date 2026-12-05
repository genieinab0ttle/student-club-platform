# Student Club Management Platform

## Team Winx

| Member | Student ID |
|---|---|
| Serik Aliya | 240107066 |
| Kanatkyzy Aruna | 240107021 |
| Arystanbek Bibinur | 240107065 |
| Nuerjuma Ahemeili | 240107120 |

## Final review branch

The proposed final platform adds a role-based dashboard, club announcements, candidate interview reservations, and club budgets/expenses. Existing meetings and room approvals remain.

- **[Run the review demo](docs/final-local-demo.md)** — exact setup, accounts, tests and build commands.
- **[Functions, rules and limitations](docs/final-review.md)**
- **[Revised final architecture](docs/final-architecture.md)**

This branch is a review proposal. Main is unchanged.

## Purpose
The platform helps SDU clubs manage meetings, room requests, announcements, recruitment interviews and basic financial records.

## Main functionality
- Sign-in with prepared accounts (HTTP Basic, BCrypt) and five roles: Club Head, Club Member, Room Coordinator, Candidate and Finance Staff.
- Meetings: create, edit, cancel, view by date. Title, date, start and end time are required; no past dates; end time must be after start time. Club heads see and change only their own club's meetings.
- Room requests: a Club Head requests a room for their meeting; only a Room Coordinator can approve or reject. Overlapping approvals for the same room are rejected (HTTP 409).
- Cancelling or rescheduling a meeting releases its room reservation.

- Announcements: heads publish; members read announcements from their own club.
- Interviews: heads create slots; candidates reserve/release their own reservation. Competing reservations have exactly one winner.
- Budgets: finance staff set allocations; heads record positive KZT expenses with textual receipt references and view the remaining balance.

## Technologies
- Frontend: JavaScript, React, Vite
- Backend: Java 17, Spring Boot, Spring Security, Jakarta Validation, Spring Data JPA
- Database: PostgreSQL 16 (tests: H2 in-memory)
- Tests: JUnit 5, Spring Boot Test, MockMvc
- Build: Maven Wrapper, npm

## Installation and start
Full step-by-step instructions (software, database, environment variables, build, test, start): **[docs/deployment.md](docs/deployment.md)**

For this branch, follow **[final-local-demo.md](docs/final-local-demo.md)** for both temporary demo and persistent PostgreSQL setup. The temporary demo does not change existing PostgreSQL data.

From the repository root, terminal 1:

```bash
bash scripts/start-demo.sh
```

Choose a password when prompted. In terminal 2, from the repository root:

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. The demo emails and exact role walkthrough are in the setup guide. Demo passwords are read from environment variables, never committed.

## Run the tests

    cd backend
    ./mvnw clean test          # Windows: .\mvnw.cmd clean test

The tests use an in-memory H2 database, so PostgreSQL is **not** needed to run them.

The suite has **33 tests** (`MeetingControllerTest`, `RoomRequestTest`, `MeetingCreatedEventTest`, `StudentClubBackendApplicationTests`, `FinalFeaturesTest`). Verified result: **33 passed, 0 failures, 0 errors, 0 skipped**. Important behaviour protected:
- Successful meeting creation is saved and returned by GET.
- Validation / business rules: past date, end time equal to start time are rejected; today is allowed (edge case).
- Permissions: anonymous access, Members creating meetings, Club Heads approving rooms and other clubs' access are rejected.
- Resilience: overlapping approvals return 409; two concurrent approvals confirm exactly one; duplicate submission creates one request; repeated cancellation is safe; a database failure does not publish a success event.


Additional coverage: own-club announcement visibility, forbidden publishing, positive expenses and exact decimal balance, financial access restrictions, interview cancellation/privacy, duplicate reservation/release, and two concurrent candidates claiming a slot.

Build commands:

```bash
cd backend
bash mvnw package
# In another terminal, from the repository root:
cd frontend
npm ci
npm run build
npm run lint
```

Frontend build/lint and live HTTP smoke checks pass. Browser visual review must still be done on the reviewer's computer.

## API

| Method | Endpoint | Role |
|---|---|---|
| GET | /api/auth/me | any signed-in user |
| GET | /api/meetings?date= | Club Head, Member |
| POST | /api/meetings | Club Head |
| PUT | /api/meetings/{id} | Club Head |
| POST | /api/meetings/{id}/cancel | Club Head |
| GET | /api/rooms, /api/room-requests | Head, Member, Coordinator |
| POST | /api/room-requests | Club Head |
| POST | /api/room-requests/{id}/approve, /reject | Room Coordinator |

Additional APIs: `/api/clubs` (signed-in directory); `/api/announcements` (head publishes, head/member read); `/api/interviews` (head creates, candidate reserves/releases); `/api/budgets/{club}` (finance allocates, head reads own club); `/api/budgets/{club}/expenses` (own-club head records). All permission checks run in the backend.

## Architecture documentation
- [Final branch architecture diagrams and changes](docs/final-architecture.md)
- [Earlier architecture overview and changes since Milestone 3](docs/architecture.md)
- [Container diagram](docs/architecture/Winx_container_diagram_M4.png) · [Component diagram](docs/architecture/Winx_component_diagram_M4.png) · [Deployment diagram](docs/architecture/Winx_deployment_diagram_M4.png)
- [ADRs](docs/adr/)
- [Deployment](docs/deployment.md) · [Security plan](docs/security.md) · [Observability plan](docs/observability.md)

## Known limitations
- One club per head/member; no membership-management UI or university SSO.
- Receipts are text references, not uploaded files. No payments, email or external calendar integration.
- H2 tests do not replace PostgreSQL concurrency verification.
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
AI tools assisted with implementing the final review branch, UI design, troubleshooting, tests, documentation and diagrams.
The team is responsible for verifying the material, making final decisions, and understanding and modifying every submitted part.
