# ADR-008: Approved rooms and capacity-limited event registration

Status: Implemented in review branch; pending team review. Simplified after review.

Context: A typed meeting location looked like a confirmed room. Students needed to register for approved public events, and club-only meetings needed different visibility. The interface must remain easy to demonstrate.

Decision: Keep one meeting entity with audience/capacity. Save a meeting and pending room request together; university room staff decide. Publish only approved activities to eligible accounts. Use five roles; STUDENT also covers interview applicants. Add simple Register/Cancel registration. Full events reject further registrations. No ticket codes or waiting list.

Reasons: Room approval and a student's registration are separate operations. One shared scheduling lock serializes approval, capacity checks, registration and rescheduling, including when an event has no registration rows yet. Event/student uniqueness prevents duplicate rows. The smaller flow is easier to explain and test.

Alternative considered: A frontend-only count cannot prevent simultaneous clients taking the last place. A waiting list and ticket system were considered but removed from this version because they are unnecessary for the selected workflow.

Consequences: Registration is saved without consuming two places on repeated requests. Cancelling frees a place; students register themselves when space is available. Rescheduling cancels registrations and requires approval/registration again. The global lock limits throughput. No automated waitlist/email process is claimed. H2 tests must be supplemented with PostgreSQL deployment checks.
