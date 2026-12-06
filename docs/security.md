# Security Plan

Status: ✅ = implemented and covered by the code/tests, planned = not implemented yet.

| # | Risk in our system | Control | Status |
|---|---|---|---|
| 1 | An unauthenticated person reads or changes data | Every API request requires login with email and password (HTTP Basic). Unknown endpoints are denied by default (`anyRequest().denyAll()`). | ✅ (`anonymousAccessIsRejected`) |
| 2 | A Club Member creates, edits or cancels meetings | Only `CLUB_HEAD` may change meetings; others get HTTP 403. Hiding buttons in the frontend is not enough. | ✅ (`memberCannotCreate`) |
| 3 | A Club Head reads or changes another club's meetings | The backend checks that the meeting belongs to the user's club. | ✅ (`otherClubCannotSeeOrChangeMeeting`) |
| 4 | A user gives themselves a privileged role (e.g. Room Coordinator) | No public registration. Users cannot choose their role or club; accounts and roles are prepared in PostgreSQL only. | ✅ |
| 5 | A Club Head approves their own room request | Only `ROOM_COORDINATOR` can approve or reject room requests. | ✅ (`headCannotApprove`) |
| 6 | Two requests book the same room at the same time | Overlap check inside a transaction with a database lock (`SchedulingLock`). | ✅ (`concurrentApprovalsConfirmExactlyOne`) |
| 7 | Passwords are exposed if the database is copied | Passwords are stored only as BCrypt hashes. | ✅ |
| 8 | Database or demo passwords are committed to GitHub | DB credentials and demo account passwords are read from environment variables, never written in the code. | ✅ |
| 9 | Another website calls our API from the browser | CORS allows only `http://localhost:5173`. | ✅ |
| 10 | Credentials are read on the network | Local preview uses HTTP on localhost. A public deployment must use HTTPS. | planned |

## Security control shown in the demo
Sign in as a Club Member and try to create a meeting → the backend rejects it with HTTP 403.

## Final review additions

| Risk | Implemented control |
|---|---|
| Candidate reads another candidate's email or releases their reservation | API hides the email from other candidates; release verifies the reservation owner |
| Member reads financial records or head accesses another club's expenses | Role checks plus club ownership checks in BudgetService |
| Two candidates reserve a slot together | Transaction and pessimistic slot-row lock; concurrent test expects exactly one winner |
| A member publishes an announcement | AnnouncementService requires CLUB_HEAD independently of UI controls |

CORS restricts browser origins but is not authentication or a general CSRF defense. The existing HTTP Basic/disabled-CSRF configuration is for localhost review. Before public deployment, use HTTPS and review credential/session handling and CSRF protection. Do not claim production security based on this demo.

## Event registration revision

- STUDENT is an administrator-provisioned database role, not a public registration or university SSO integration.
- PUBLIC means visible to approved student accounts; it does not mean anonymous internet access.
- Pending/rejected events are hidden at the API/service level. CLUB_ONLY events require own-club membership or leadership.
- Event rosters containing names/emails are restricted to the owning club head. Students receive only their own reservation references and statuses.
- Capacity/approval checks and reservation changes share a database lock. A unique event/student constraint prevents duplicate records.
- Physical interviews must refer to an approved own-club room booking; arbitrary room names cannot establish a booking.
