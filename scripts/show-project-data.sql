-- Read-only demonstration queries. Run in pgAdmin/DBeaver Query Tool or psql.
-- Use the application's PostgreSQL database (normal profile), not the temporary H2 demo.

-- 1. Accounts and their five allowed roles. Password hashes are deliberately omitted.
SELECT id, email, display_name, role, club_code
FROM app_users
ORDER BY id;

-- 2. Saved meetings/events and their room approval history.
SELECT m.id, m.title, m.audience, m.date, m.time, m.end_time,
       m.capacity, m.status AS meeting_status,
       r.name AS requested_room, rr.status AS room_approval
FROM meetings m
LEFT JOIN room_requests rr ON rr.meeting_id = m.id
LEFT JOIN rooms r ON r.id = rr.room_id
ORDER BY m.id DESC, rr.id DESC;

-- 3. Students registered for events and cancelled registrations.
SELECT er.id, m.title, er.student_email, er.status
FROM event_registrations er
JOIN meetings m ON m.id = er.meeting_id
ORDER BY er.id DESC;
