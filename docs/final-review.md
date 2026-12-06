# What the platform does

The platform organizes SDU club activities. It distinguishes a club (the organization), a club-only meeting and a public student event. A room booking and a student's reservation are different operations.

## Roles

- Student: reads approved public events from different clubs, filters by club, reserves/cancels a place and views their ticket or waiting-list position.
- Club member: the same public events plus their own club's approved private meetings; reads club announcements.
- Club head: creates/edits/cancels their club's meetings/events, requests university rooms, publishes announcements, manages interviews, sees participant lists and records club expenses.
- Room coordinator: university staff who approve/reject requests; only approved non-overlapping requests reserve university rooms.
- Candidate: public-event access plus recruitment interview reservations.
- Finance staff: set club allocations and review financial records. This role cannot approve rooms.

Accounts, roles and one-club membership are prepared in the database. There is no public account registration or university SSO verification.

## The main workflow

1. Head chooses title, future date/time, audience, capacity and room in one form.
2. **Save and request approval** atomically saves the meeting and a PENDING room request.
3. Pending/rejected drafts are visible to the head and coordinator, not to ordinary members/students.
4. Coordinator approves or rejects. Approval checks conflicts and room capacity. The approved room is authoritative; typed location text does not reserve anything.
5. Approved PUBLIC events appear to approved student accounts; approved CLUB_ONLY meetings appear only to members/heads of that club.
6. Student reserves a place. They receive a CONFIRMED reservation and a unique reference code while capacity remains. A full event offers a waiting list, not a confirmed ticket.
7. Cancelling a confirmed reservation promotes the earliest eligible waiting student. The student presses Refresh to see a changed status; no email is sent.
8. Head can see names, emails and reservation statuses for their own event only. Students cannot read the participant list.

## Consistency rules

- The event capacity is positive and cannot exceed its approved room's capacity.
- The shared database scheduling lock protects approval, event seat changes and meeting updates. A unique `(meeting_id, student_email)` constraint also prevents duplicate registrations.
- Duplicate active reservations return the existing result without using another place. Repeated cancellation has no additional effect.
- Waiting-list order is request time, then registration ID. Rejoining after cancellation puts the student at the back.
- Capacity cannot be reduced below confirmed reservations. Increasing capacity within the room limit promotes waiting students.
- Audience cannot change while there are active reservations; cancel/recreate the event or clear reservations first.
- Changing date, time or room invalidates the room approval, cancels event reservations and linked physical interview slots, and requires approval again. Students must reserve again after the new approval.
- Meeting cancellation releases its room, hides the event and cancels confirmed/waiting registrations. Cancelled registration history remains visible in My reservations.
- Legacy low-level meeting endpoints may save a head-only draft, but cannot obtain a room or publish an event without approval.

## Other functions

Announcements belong to a club and are published only by its head.

Interview slots are online or use an approved room booking belonging to the head's club. Physical slots must fit the approved date/time and cannot overlap within that booking. A typed room name bypasses no approval. Each slot has at most one candidate; duplicate delivery is safe and only the owner can release a reservation.

Finance staff replace a club's total allocation; heads record positive KZT expenses with date, description and textual receipt reference. Remaining = allocation − recorded expenses, using BigDecimal. A negative remaining balance is visible; spending is not automatically blocked. No real money transfers or uploaded receipts exist.

## Limits

Local HTTP Basic authentication needs HTTPS and a reviewed session/CSRF approach for public use. Accounts and memberships have no management screen. There are no external email/storage/payment/SSO integrations, paid tickets, QR scanning or check-in system. The code on a reservation is a reference, not a paid or independently verifiable ticket. UI refresh is manual; no real-time updates or email notifications are claimed. The global lock favors correctness over throughput. H2 tests do not replace PostgreSQL deployment/concurrency verification. Demo provisioning does not reset existing PostgreSQL passwords.

This branch is an AI-assisted review implementation; main is unchanged. Contribution evidence must describe actual work.
