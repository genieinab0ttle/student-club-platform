# Current project: five roles and simple event registration

The platform organizes SDU club activities. A club is the organization. A club-only meeting is for that club's members. A public event is available to approved student accounts from different clubs. Reserving a university room and registering a student for an event are separate operations.

## Five roles

- **Student:** browses approved public events, filters by club, registers/cancels a place and can book/cancel a recruitment interview slot. There is no separate Candidate role.
- **Member:** the public-event functions plus their own club's approved private meetings and announcements.
- **Club Head:** manages their own club's meetings/events, room requests, announcements, interview slots, participant lists and expense records.
- **Room Coordinator:** university staff who approve/reject room requests. Finance staff cannot approve rooms.
- **Finance Staff:** sets club budget allocations and views financial records.

Accounts and one-club membership are prepared in the database; users cannot self-register or choose a privileged role. Booking an interview does not automatically make a student a club member. Membership administration/university SSO is not implemented.

## Main workflow

1. Head chooses title, future date/time, audience, capacity and room.
2. **Save and request approval** saves the meeting and a PENDING room request in one transaction. Selecting a room does not reserve it.
3. Pending/rejected drafts are visible to the head and coordinator, not to ordinary members/students.
4. Coordinator approves/rejects. Approved intervals for the same room cannot overlap. Meeting capacity cannot exceed room capacity.
5. Approved PUBLIC events appear to students; approved CLUB_ONLY meetings are restricted to their club's members/heads. The actual room comes from the approved request.
6. Student clicks **Register**. The registration is saved and shown as **Registered** in My registrations. No ticket, confirmation code or waiting list is used.
7. When capacity is reached, the button is **Full** and the backend rejects further registration. Cancelling frees a place; another student may then register.
8. A head sees the names/emails/statuses of participants for their own events only. Students cannot access the roster.

## Important rules

- Positive capacity and valid future room-request date/time. Meeting end follows start.
- Repeating an active registration returns the existing result; it does not consume another place. Repeated cancellation has no extra effect.
- A shared database scheduling lock protects room approval, capacity changes, rescheduling and event registrations. A unique event/student constraint prevents duplicate registration rows.
- Capacity cannot be reduced below registered students. Increasing capacity opens places for new registration.
- Audience cannot change while students are registered. Cancel/recreate the event if necessary.
- Changing the room/date/time closes previous registrations and requires room approval again. Students must register again after reapproval. Cancellation hides the event and releases its room.
- Legacy low-level meeting endpoints may save a head-only draft but cannot obtain a room or publish it without approval.

## Other functions

Announcements belong to a club: heads publish, their members read.

Student interview booking is separate from event registration. The head creates a dated slot; a student books/cancels their own slot; one student per slot. Online interviews use no university room. A physical slot must fit an approved own-club room booking. Changing/cancelling that booking closes the linked slots. Students cannot cancel another student's interview reservation.

Finance staff replace a club's total allocation. Heads record positive KZT expenses with date, description and textual receipt reference. Remaining = allocation minus expenses, using BigDecimal. Negative balances are displayed; no payment or receipt upload is implemented.

## Tests and demonstration

The suite contains 58 small test cases across the whole application, not 58 features or services. The assignment requires at least four meaningful tests, not exactly four. For the defense, explain these four examples: successful registration after approval; invalid past meeting date; adjacent room intervals allowed; simultaneous last-place registrations have one winner. They cover success, validation, an edge case, integration and resilience. Other tests are regression protection, not extra functionality to demonstrate individually.

## Data storage and limits

Normal mode saves to PostgreSQL. The isolated review demo/test mode uses temporary H2 and resets. The application has no general admin panel. Use pgAdmin, DBeaver or `scripts/show-project-data.sql` against PostgreSQL to show saved accounts, meetings, approvals and registrations; no passwords are selected.

Java/Spring Boot, JavaScript/React, HTML/JSX, CSS and PostgreSQL are unchanged. No new application language, microservices, broker, paid tickets or queue system is introduced.

Local HTTP Basic needs HTTPS and a reviewed session/CSRF solution for public use. There is no university SSO, account/membership UI, email/push, file uploads, payments or monitoring platform. Refresh the UI to see another user's changes. One global scheduling lock favors correctness over throughput. H2 tests do not prove PostgreSQL locking behavior. Existing PostgreSQL demo passwords are not reset by environment changes.

## Four core tests for the defense

From the repository root:

```bash
bash scripts/test-core.sh
```

This runs exactly four existing cases: successful approval/registration integration, invalid past date, adjacent room times (edge case), and concurrent last-place registration (resilience). The full 58-case suite is still available with `cd backend` then `bash mvnw test`. There are not 58 features to demonstrate.
