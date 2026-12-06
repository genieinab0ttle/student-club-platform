# Observability Plan

How the team understands what is happening when the system runs.
Status: ✅ = implemented, planned = not implemented yet.

## 1. Important events to log

| Event | Level | Where | Status |
|---|---|---|---|
| Meeting creation confirmed (meeting id, title) | INFO | `MeetingCreatedConfirmationConsumer` | ✅ |
| Room request submitted (request, meeting, room) | INFO | `RoomService` | ✅ |
| Room request approved / rejected | INFO | `RoomService` | ✅ |
| Room approval rejected because of an overlapping booking | WARN | `RoomService` | ✅ |
| Room reservation released after a meeting is cancelled or changed | INFO | `RoomService` | ✅ |
| Database connection error or unexpected exception | ERROR | Spring Boot | ✅ default logging |
| Failed login (HTTP 401) and access denied (HTTP 403) | WARN | Spring Security | planned |
| Meeting rejected because of invalid input (HTTP 400) | WARN | `MeetingController` | planned |

Logs are written to the backend console. Passwords and Authorization headers are never logged.

## 2. Useful metric

| Metric | Why it is useful |
|---|---|
| Number of room approvals rejected because of conflicts per day (count of the WARN log) | Shows how often rooms are double-requested |
| Number of failed logins (HTTP 401) per hour | A sudden increase can mean someone is guessing passwords |

Planned implementation: Spring Boot Actuator + Micrometer counters.

## 3. How the team notices a failure

1. **Automated tests** – `mvnw clean test` fails before a broken change is merged.
2. **WARN / ERROR logs** – a room conflict creates a WARN log; a database problem creates an ERROR log and the backend does not start.
3. **Frontend message** – if the API returns an error, the user sees an error message instead of the data.
4. **Health check (planned)** – `GET /actuator/health` returns `DOWN` when the database is unavailable.

## Failure shown in the demo
The coordinator approves two overlapping requests for the same room → the second one is rejected with HTTP 409 and the backend logs `Room approval conflict`.

## Final review modules

Database exceptions from the new REST controllers produce an ERROR log and a generic HTTP 503 message through `ApiErrors`. Reservation conflicts return HTTP 409. Announcements, interview reservations and expense creation do not yet have a complete audit trail.

Planned additions: log interview reservation accepted/rejected using slot ID and outcome (without credentials); count rejected interview reservations and HTTP 5xx responses per minute. An administrator should investigate repeated 503 responses using the backend ERROR log. These counters/alerts are a plan, not an installed monitoring platform.

## Event registration revision

Implemented INFO logs: event reservation recorded (event ID, registration ID, status); cancellation; waiting-list promotion; organizer change closing registrations. Names, passwords, Authorization headers and ticket codes are not logged by these messages.

Useful planned counters: confirmed reservations per event, rejected/failed reservation requests per minute and waiting-list length. Existing API counts show event occupancy; there is no automatic alerting platform. Staff can investigate errors through backend logs and the head can inspect participant status. A waiting student must refresh the UI to see promotion; no email delivery is claimed.
