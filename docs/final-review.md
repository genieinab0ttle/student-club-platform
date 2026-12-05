# Final platform review branch

This branch extends the existing semester project. It keeps the Java/Spring Boot modular monolith, PostgreSQL persistence, and React frontend. It is a review proposal, not an approved change to main.

## Implemented business workflows

| Role | Allowed actions |
|---|---|
| Club head | Own-club meeting creation/edit/cancel; room requests; announcements; interview slots; expense records and budget view |
| Club member | Own-club meetings, room-request status and announcements |
| Room coordinator | All room requests; approve/reject pending requests |
| Candidate | View published interview slots; reserve/release their own reservation |
| Finance staff | Set club budget allocations; review expenses and balances for any club |

Account role and membership are stored in the backend database, not selected on the login screen. Accounts are provisioned by an administrator/demo initializer. No public registration or university authentication integration is claimed. One club per head/member account is supported.

## Rules to explain in the defense

- A meeting needs a title, date, start/end and location. The date cannot be in the past and the end follows the start. A head can change only their own club's active meetings.
- A room request is pending until a coordinator approves it. Approved intervals for the same room cannot overlap; touching intervals are allowed. Cancellation or rescheduling invalidates the reservation. A shared database lock protects competing approvals.
- Only a head publishes announcements, visible only inside their club.
- An interview slot must start in the future, with end after start. Only one candidate can reserve it. A database row lock protects competing reservations; repeating the same reservation is idempotent. Another candidate cannot release it. Cancellation by the owning head releases the reservation and closes the slot.
- Finance staff set a total allocation, rather than add money to the existing allocation. A head records positive expenses for their own club. Decimal arithmetic calculates remaining = allocation − expenses. Amounts are KZT. Expenses may exceed allocation and display a negative balance; no unagreed spending-limit rule was introduced.
- A receipt reference is text. There are no real payments or uploaded receipt files.

## Run and review

See [final-local-demo.md](final-local-demo.md). The temporary H2 demo and persistent PostgreSQL application are explicitly separate. Reviewers should try each role, including direct forbidden API calls, rather than relying only on hidden buttons.

## Known limitations

HTTP Basic is a local demonstration mechanism. A production release needs HTTPS, a reviewed session/token approach and CSRF protection appropriate to that approach. Demo provisioning creates missing accounts; it does not reset passwords on existing accounts. Membership administration, university SSO, email, file storage, payments and monitoring dashboards are not implemented. H2 tests do not prove PostgreSQL locking behavior; run the competing-reservation scenario on PostgreSQL before production deployment. Calendar filtering is a date-based club meeting view, not an external calendar integration.

Team contribution evidence must describe actual work. Do not assign these new changes to absent team members simply because they push a copy.
