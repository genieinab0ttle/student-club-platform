# Security Plan

Status: ✅ = implemented and checked in the code, planned = not implemented yet.

| # | Risk in our system | Control | Status |
|---|---|---|---|
| 1 | An unauthenticated person creates or changes meetings | Every API request requires login with email and password (HTTP Basic). Unknown requests are denied by default. | ✅ |
| 2 | A Club Member creates, edits or cancels meetings | The backend allows changing meetings only for the `CLUB_HEAD` role (HTTP 403 for others). Hiding buttons in the frontend is not enough. | ✅ |
| 3 | A Club Head changes another club's meetings | The backend checks that the meeting belongs to the user's club. | planned (Part 2) |
| 4 | A user gives themselves a privileged role (e.g. Room Coordinator) | No public registration. Users cannot choose their role or club; accounts and roles are prepared in PostgreSQL only. | ✅ |
| 5 | A Club Head approves their own room request | Only `ROOM_COORDINATOR` can approve or reject room requests. | planned (Part 3) |
| 6 | Passwords are exposed if the database is copied | Passwords are stored only as BCrypt hashes. | ✅ |
| 7 | Database or demo passwords are committed to GitHub | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and demo account passwords are read from environment variables. `.env` files are in `.gitignore`. | ✅ |
| 8 | Credentials are read on the network | Local preview uses HTTP on localhost. A public deployment must use HTTPS. | planned |
| 9 | Another website calls our API from the browser | CORS allows only the frontend origin `http://localhost:5173`. | ✅ |

## Security control shown in the demo
Sign in as a Club Member and try to create a meeting → the backend rejects it with HTTP 403.
