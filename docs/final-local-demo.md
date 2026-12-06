# Run the final review branch locally

Requirements: Git, JDK 17 or 21 (a full JDK, not just a JRE), Node.js 22.12+ and npm. Maven is supplied by the wrapper. The first run needs internet access for dependencies. The backend uses port 8080 and Vite uses port 5173.

## 1. Select the review branch

From your existing repository, save/commit local work first. Then:

```bash
git fetch origin
git switch feature/final-platform
git pull --ff-only
```

Do not merge into main until the team reviews the result.

## 2. Fast isolated demo, without PostgreSQL setup

From the repository root, in terminal 1:

```bash
bash scripts/start-demo.sh
```

Type a password with at least eight characters when prompted. Input is hidden. It is not written into the repository. Wait for `Started StudentClubBackendApplication`.

This profile uses a temporary H2 database and explicit sample meetings, a pending room request, an announcement, interview slots and a budget. Restarting the backend resets this demo data. It does not alter an existing PostgreSQL database.

In terminal 2, from the repository root:

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. Use your chosen demo password with:

| Email | Role |
|---|---|
| head@sdu.edu.kz | Club head |
| member@sdu.edu.kz | Club member |
| coordinator@sdu.edu.kz | Room coordinator |
| finance@sdu.edu.kz | Finance staff |
| student@sdu.edu.kz | Student |
| secondstudent@sdu.edu.kz | Second student (isolated demo only) |
| roboticshead@sdu.edu.kz | Robotics head (isolated demo only) |

If you previously exported custom `DEMO_*_EMAIL` values, those override the defaults. Use a private browser window or sign out to switch roles. Credentials remain in frontend memory and are cleared by a page reload.

## 3. Persistent PostgreSQL mode

Use PostgreSQL 16. For a new local database, from an administrator's terminal:

```bash
createuser --pwprompt winx_app
createdb --owner=winx_app student_club
```

These commands use your local PostgreSQL administrator connection. For a server on port 5433, add `-h localhost -p 5433 -U YOUR_ADMIN_USER` to each command. Set `DB_USERNAME=winx_app` and enter the password you chose. Do not recreate an existing database.

 Existing database users should take a backup and run `scripts/upgrade-existing-postgres.sql` once before starting this branch. It adds meeting versions, audience/capacity, room capacity, an interview booking link and the five account roles. Existing draft/legacy room text is not treated as approval. Example for Bibinur's existing setup:

```bash
/opt/homebrew/opt/postgresql@16/bin/psql -h localhost -p 5433 -U imbibka -d student_club -f scripts/upgrade-existing-postgres.sql
```

Only start PostgreSQL if it is not already accepting connections. Configure this terminal (replace placeholders with your own settings):

```bash
export DB_URL='jdbc:postgresql://localhost:5433/student_club'
export DB_USERNAME='your_database_user'
# Only if your PostgreSQL role requires a password:
read -r -s 'DB_PASSWORD?Database password: '; export DB_PASSWORD; echo
export DEMO_ACCOUNTS_ENABLED=true
read -r -s 'DEMO_PASSWORD?Choose demo account password: '; export DEMO_PASSWORD; echo
export DEMO_HEAD_PASSWORD="$DEMO_PASSWORD" DEMO_MEMBER_PASSWORD="$DEMO_PASSWORD"
export DEMO_COORDINATOR_PASSWORD="$DEMO_PASSWORD"
export DEMO_FINANCE_PASSWORD="$DEMO_PASSWORD" DEMO_STUDENT_PASSWORD="$DEMO_PASSWORD"
cd backend
bash mvnw spring-boot:run
```

The `read` prompts above use macOS's default zsh syntax. Normal PostgreSQL mode creates missing demo accounts only when explicitly enabled. It does not add sample meetings or reset existing accounts. A changed environment password does not replace a password already stored as a BCrypt hash.

## 4. Tests and build

Tests run in H2, independently of PostgreSQL and demo passwords:

```bash
cd backend
bash mvnw clean test
bash mvnw package
```

Frontend, in its own terminal:

```bash
cd frontend
npm ci
npm run build
npm run lint
```

Read the actual Maven summary; never present a previous run as the current result. Test reports are in `backend/target/surefire-reports/`.

## 5. Suggested simple review

1. Head creates a PUBLIC event with capacity and chooses a room in the same form.
2. Student cannot see the pending event.
3. Coordinator approves it; student refreshes and sees the approved event/room.
4. Student clicks Register and sees Registered. The demo workshop has one place, so one registration fills it. No ticket/code is used.
5. Another student sees Full; repeated registration cannot create an extra place. Cancel registration to free the place.
6. Head opens Participants. Member sees only their club's approved private meetings; a general student does not.
7. Student can also book/cancel an interview slot using the same account.
8. Show a saved PostgreSQL record (normal mode) and explain four important tests. The full suite can run together; it does not require presenting each case.

A test failure or unavailable backend must be fixed before the defense. A successful frontend build alone does not verify the database workflows.

## PostgreSQL upgrade notes

Run `scripts/upgrade-existing-postgres.sql` from the repository root against an existing database before the new backend. Start the normal profile after upgrading so Hibernate creates the event-registration table. Old physical interview slots with no booking link are not available to students: cancel/recreate them with an approved booking or choose Online. Prepared Student accounts in persistent mode require `DEMO_STUDENT_PASSWORD`; the second student/Robotics head examples are seeded only in the isolated demo.

## View PostgreSQL data

There is no custom admin panel. In pgAdmin or DBeaver, open the application database and run `scripts/show-project-data.sql`. On Bibinur's Mac, from the repository root, the same read-only queries can be run with:

```bash
/opt/homebrew/opt/postgresql@16/bin/psql -h localhost -p 5433 -U imbibka -d student_club -f scripts/show-project-data.sql
```

First start the application in normal PostgreSQL mode and create an event/registration there. The temporary H2 demo is separate. A password prompt, if shown, is for your PostgreSQL account.
