> Earlier Milestone 4 setup. Use [current local setup](final-local-demo.md) for the six-role event-registration version.

# Deployment (Option B: reproducible local deployment)

Everything runs on one machine: React (Vite) on port 5173, Spring Boot on port 8080, PostgreSQL on port 5432 or 5433.
See the deployment diagram: `docs/architecture/Winx_deployment_diagram_M4.png`.

## 1. Required software
- Git
- JDK 17 or newer
- Node.js and npm
- PostgreSQL 16 (only for running the application; the tests use an in-memory H2 database)

## 2. Get the project
    git clone https://github.com/genieinab0ttle/student-club-platform.git
    cd student-club-platform

## 3. Database setup
Start PostgreSQL and create an empty database. Tables are created by Hibernate (`ddl-auto=update`).

    createdb -U postgres student_club

## 4. Environment variables
Set them in the terminal where the backend runs. Never commit real values.

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` | JDBC URL | `jdbc:postgresql://localhost:5433/student_club` |
| `DB_USERNAME` | PostgreSQL user | required |
| `DB_PASSWORD` | PostgreSQL password | empty |
| `DEMO_ACCOUNTS_ENABLED` | Create the 3 demo accounts on startup | `false` |
| `DEMO_HEAD_EMAIL` / `DEMO_HEAD_PASSWORD` | Demo Club Head | `head@stu.sdu.edu.kz` / required |
| `DEMO_MEMBER_EMAIL` / `DEMO_MEMBER_PASSWORD` | Demo Club Member | `member@stu.sdu.edu.kz` / required |
| `DEMO_COORDINATOR_EMAIL` / `DEMO_COORDINATOR_PASSWORD` | Demo Room Coordinator | `coordinator@stu.sdu.edu.kz` / required |

macOS / Linux:

    export DB_USERNAME=postgres
    export DB_PASSWORD=your_password
    export DB_URL=jdbc:postgresql://localhost:5432/student_club
    export DEMO_ACCOUNTS_ENABLED=true
    export DEMO_HEAD_PASSWORD=choose_a_password
    export DEMO_MEMBER_PASSWORD=choose_a_password
    export DEMO_COORDINATOR_PASSWORD=choose_a_password

Windows PowerShell: use `$env:DB_USERNAME="postgres"` and the same names.

## 5. Test (backend)
    cd backend
    ./mvnw clean test          # Windows: .\mvnw.cmd clean test

The tests use an in-memory H2 database (`backend/src/test/resources/application.properties`), so PostgreSQL and environment variables are not needed for the tests.

## 6. Build and start
Backend (terminal 1, in `backend`):

    ./mvnw clean package
    ./mvnw spring-boot:run     # Windows: .\mvnw.cmd spring-boot:run

Frontend (terminal 2, in `frontend`):

    npm ci
    npm run dev

Open http://localhost:5173 and sign in with a demo account.
Use `localhost:5173` exactly – CORS allows only this origin.
