# Student Club Management Platform — Team Winx

SDU clubs organize approved meetings/events, reserve university rooms, publish announcements, recruit candidates and record expenses. Students browse approved events from different clubs and register for a place.

This is the final review branch, not a change already merged into main. The original semester history remains. The interface deliberately uses a short menu, forms and tables.

## Main workflow

1. A club head creates a meeting/event, chooses **Club members only** or **All SDU students**, enters capacity and selects a room.
2. **Save and request approval** saves the activity and creates a pending request. It is hidden from ordinary members/students.
3. University room staff approve or reject the request. A room is never obtained merely by selecting its name. Overlapping approvals and capacity above room limits are rejected.
4. Approved public events appear to approved student accounts; club-only meetings appear only to their club's members/heads.
5. Students click Register. Full events close registration; cancelling frees a place for another student. No tickets, codes or waiting list are used.
6. Rescheduling/changing room requires approval again and cancels old reservations; cancelled activities disappear from the available feed. The student must reserve again after reapproval.

## Five roles

Student; Club Member; Club Head; Room Coordinator; Finance Staff. Student also covers interview applicants; there is no separate Candidate role. Roles and membership come from prepared database accounts, not a role picker or self-registration. Public events are available to approved student accounts, not anonymous internet users. University SSO is not implemented.

Other features: club announcements; online or approved-room interview slots; student interview booking/cancellation; club allocation and expense records in KZT; head-only participant lists.

## Technologies and architecture

React/JavaScript/CSS + Vite; Java 17+ + Spring Boot/Security/Validation/Data JPA; PostgreSQL 16 for persistent use; H2 for tests and the isolated demo. JUnit, MockMvc and Mockito test the backend.

The backend is one modular monolith with Controller → Service → Repository layers. Modules communicate through public services and synchronous Spring events. A shared database scheduling lock protects room approval, capacity changes and event reservations; interview slots also use row locks. Financial amounts use BigDecimal. No Kafka, RabbitMQ, payment processor or external notification service is required.

## Run the temporary demo

Requirements: full JDK 17 or 21, Node.js 22.12+, npm and internet access for the first dependency download.

From the repository root, terminal 1:

```bash
bash scripts/start-demo.sh
```

Choose a password with at least eight characters. From the repository root, terminal 2:

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. Main demo accounts: `student@sdu.edu.kz`, `head@sdu.edu.kz`, `member@sdu.edu.kz`, `coordinator@sdu.edu.kz`, `finance@sdu.edu.kz`. All use the password you entered. The isolated demo also prepares `secondstudent@sdu.edu.kz` and `roboticshead@sdu.edu.kz` with that password for concurrency/cross-club demonstrations.

The demo contains approved public events from Winx and Robotics, an approved private Winx meeting, and a pending event hidden from students. H2 demo data resets on restart and never modifies your PostgreSQL database.

For persistent PostgreSQL setup, credentials, existing-database upgrade and exact commands, follow [local deployment](docs/final-local-demo.md).

## Tests and build

From `backend`:

```bash
bash mvnw clean test
bash mvnw package
```

The suite uses H2 and requires no PostgreSQL connection or demo passwords. It contains **58 tests** protecting success, validation, ownership, approval visibility, last-place races, duplicates, full-event rejection, rescheduling, interview room approval and failure behavior. Generated reports: `backend/target/surefire-reports/`.

From `frontend`:

```bash
npm ci
npm run build
npm run lint
```

## Important API routes

- `/api/auth/me`: current approved account.
- `/api/room-requests/meetings`: head creates meeting + request atomically; PUT `/{id}` edits and re-requests if needed.
- `/api/meetings`: head's draft/approved activities; members get only approved own-club meetings. Low-level creation creates a draft, not a room booking.
- `/api/room-requests/{id}/approve` or `/reject`: room coordinator only.
- `/api/events`: approved upcoming activities visible to the account.
- `/api/events/{id}/register` or `/cancel`: register or cancel the current user's place.
- `/api/events/my-registrations`: own registrations and statuses.
- `/api/events/{id}/participants`: owning head only.
- `/api/announcements`, `/api/interviews`, `/api/budgets/{club}`: club communication, recruitment and financial records, with backend access checks.

## Documentation

- [Current functions, roles and exact rules](docs/final-review.md)
- [Current architecture and diagrams](docs/final-architecture.md)
- [Architecture decisions](docs/adr/)
- [Local deployment](docs/final-local-demo.md)
- [Security](docs/security.md) · [Observability](docs/observability.md)

Older M3/M4 diagrams remain as historical records. The current architecture link above is authoritative for this branch.

## Known limitations

Local HTTP Basic requires HTTPS and further authentication/CSRF review for public deployment. No account/membership administration UI, university SSO, email, real-time push, file uploads, payments, QR/check-in or independently verifiable ticket service is implemented. There is no ticket-code or waiting-list function. Another user's changes are seen on refresh. One club per member/head account is supported. The global scheduling lock limits throughput. H2 tests do not prove PostgreSQL behavior. Finance supports recording and viewing, not expense correction/audit history. Existing demo passwords in PostgreSQL are not reset by environment changes.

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

## Show saved data during the defense

Normal mode uses PostgreSQL; the isolated H2 demo does not write to PostgreSQL. Open pgAdmin/DBeaver and run [these read-only SQL queries](scripts/show-project-data.sql), or use psql. They show saved meetings, room approvals and registrations without selecting password hashes. No application admin role/panel is needed.

The test count is not a feature count. The assignment asks for at least four tests. Explain four representative cases in the defense; the full suite protects the rest of the project. See [the four examples](docs/final-review.md#tests-and-demonstration).

## Four core tests for the defense

From the repository root:

```bash
bash scripts/test-core.sh
```

This runs exactly four existing cases: successful approval/registration integration, invalid past date, adjacent room times (edge case), and concurrent last-place registration (resilience). The full 58-case suite is still available with `cd backend` then `bash mvnw test`. There are not 58 features to demonstrate.
