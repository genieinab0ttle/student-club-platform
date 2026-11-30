# Observability Plan

How the team understands what is happening when the system runs.
Status: ✅ = implemented, planned = not implemented yet.

## 1. Important events to log

| Event | Level | Status |
|---|---|---|
| Meeting created (meeting id, club, user) | INFO | planned |
| Meeting rejected: blank field, past date, end time before start time (HTTP 400) | WARN | planned |
| Failed login – wrong email or password (HTTP 401) | WARN | planned |
| Access denied, e.g. a Member tries to create a meeting (HTTP 403) | WARN | planned |
| Room request approved / rejected | INFO | planned |
| Room approval rejected because of a booking conflict | WARN | planned |
| Database connection error or unexpected exception | ERROR | ✅ default Spring Boot logging |

Logs are written to the backend console. Passwords and Authorization headers are never logged.

## 2. Useful metric

| Metric | Why it is useful |
|---|---|
| Number of rejected room approvals because of conflicts per day | Shows how often rooms are double-requested |
| Number of failed logins (HTTP 401) per hour | A sudden increase can mean someone is guessing passwords |

Planned implementation: Spring Boot Actuator + Micrometer counters.

## 3. How the team notices a failure

1. **Automated tests** – `mvnw clean test` fails before a broken change is merged.
2. **ERROR log** – if PostgreSQL is not running or the DB password is wrong, the backend logs an ERROR at startup and does not start.
3. **Frontend message** – if the API is unreachable or returns an error, the user sees an error message instead of the data.
4. **Health check (planned)** – `GET /actuator/health` returns `DOWN` when the database is unavailable.

## Failure shown in the demo
Stop PostgreSQL → the backend logs a database connection ERROR → the frontend shows an error instead of the meetings.
