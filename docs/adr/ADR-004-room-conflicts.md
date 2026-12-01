# ADR-004: Prevent conflicting room approvals with a transaction and a database lock

**Status:** Accepted (implemented in Milestone 4)

## Context
A Room Coordinator approves room requests. Two approved bookings for the same room must not overlap
(17:00–18:00 and 17:30–18:30 conflict; 17:00–18:00 and 18:00–19:00 do not).
Two coordinators can click "approve" at the same moment. If both requests check for conflicts before either is saved, both could be approved.
A meeting can also be cancelled or rescheduled after its room was approved.

## Decision
- `RoomService` checks overlaps against **approved** requests only; pending requests do not reserve a room.
- Submitting, approving and releasing run inside one transaction that first calls `SchedulingLock.acquire()`.
  It takes a **pessimistic write lock** on one row of the `scheduling_guard` table, so these operations run one after another.
- A conflicting approval returns **HTTP 409** and writes a WARN log.
- When a meeting is cancelled or its time changes, `MeetingService` publishes `MeetingCancelled` / `MeetingScheduleChanged`.
  `RoomMeetingListener` releases the room, and a new request is needed.

## Reasons
- The lock removes the race condition: the second approval sees the first one and is rejected.
- It works the same on PostgreSQL and on the H2 test database.
- Simple to understand and to test (`concurrentApprovalsConfirmExactlyOne`, `overlappingApprovalReturnsConflict`, `adjacentTimesCanBothBeApproved`).
- Events keep the Meetings module independent of the Rooms module.

## Alternative considered
**PostgreSQL exclusion constraint on time ranges.** Strongest guarantee in the database itself, but PostgreSQL-specific and not supported by the H2 test database.

**Optimistic locking (retry on version conflict).** Less blocking, but needs retry logic and still allows two different rows to be approved at the same time.

## Consequences
**Positive**
- Double booking is prevented, and this is covered by a concurrency test.
- Cancelling or rescheduling a meeting automatically frees its room.

**Negative**
- One global lock means scheduling operations wait for each other. This is fine for one university, but would be a bottleneck at large scale.
- The lock row must exist (it is created on startup by `seedRooms()`).
