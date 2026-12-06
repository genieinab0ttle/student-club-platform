# ADR-008: Approval-gated event publication and capacity reservations

Status: Implemented in review branch; pending team review.

Context: Saving a meeting location previously looked like a confirmed room booking, and students could not reserve event places. Club-only and public activities also needed different visibility.

Decision: Keep one meeting entity with audience and capacity. Save a meeting plus its room request in one transaction. Publish to the appropriate student/member feed only after room approval. Add STUDENT and a separate event-registration module. Serialize reservation/cancellation with the existing scheduling guard, also used by approval and rescheduling. Add unique event/student registration and a FIFO waiting list. Physical interviews use an existing approved booking.

Reasons: Room approval and individual seat reservation are different business operations. A shared lock prevents capacity or approval checks from racing against changes, including when the event has no registration rows yet. A relational uniqueness constraint provides extra duplicate protection.

Alternative considered: A frontend-only counter or locking individual registrations. Frontend checks are bypassable; locking a nonexistent reservation does not serialize the last-place check. Separate event/meeting services would add unnecessary deployment complexity.

Consequences: Students cannot see drafts or overbook an event. Rescheduling explicitly cancels old reservations and requires reapproval/rebooking. The global lock serializes unrelated scheduling work and limits throughput. Waitlist promotions are visible after refresh; notifications and an outbox are not implemented. H2 tests cover races but PostgreSQL must also be verified for deployment.
