-- Existing databases only. Take a backup, then run this script before starting the new backend.
-- Fresh databases get the new tables/columns from Hibernate and do not need this script.
BEGIN;
ALTER TABLE meetings ADD COLUMN IF NOT EXISTS version BIGINT DEFAULT 0;
UPDATE meetings SET version=0 WHERE version IS NULL;
ALTER TABLE meetings ADD COLUMN IF NOT EXISTS audience VARCHAR(30) DEFAULT 'CLUB_ONLY';
ALTER TABLE meetings ADD COLUMN IF NOT EXISTS capacity INTEGER DEFAULT 20;
UPDATE meetings SET audience='CLUB_ONLY' WHERE audience IS NULL;
UPDATE meetings SET capacity=20 WHERE capacity IS NULL;
ALTER TABLE rooms ADD COLUMN IF NOT EXISTS capacity INTEGER;
UPDATE rooms SET capacity=CASE name WHEN 'g108' THEN 40 WHEN 'h02' THEN 20 ELSE 30 END WHERE capacity IS NULL;
ALTER TABLE IF EXISTS interview_slots ADD COLUMN IF NOT EXISTS meeting_id BIGINT;
ALTER TABLE app_users DROP CONSTRAINT IF EXISTS app_users_role_check;
UPDATE app_users SET role='STUDENT' WHERE role='CANDIDATE';
ALTER TABLE app_users ADD CONSTRAINT app_users_role_check
 CHECK (role IN ('CLUB_HEAD','MEMBER','ROOM_COORDINATOR','FINANCE_STAFF','STUDENT'));
-- Obsolete fields/data from the earlier review version are no longer part of the application.
DO $$ BEGIN
 IF to_regclass('public.event_registrations') IS NOT NULL THEN
  ALTER TABLE event_registrations DROP CONSTRAINT IF EXISTS event_registrations_status_check;
  UPDATE event_registrations SET status='CANCELLED' WHERE status='WAITLISTED';
  ALTER TABLE event_registrations DROP COLUMN IF EXISTS ticket_code;
  ALTER TABLE event_registrations ADD CONSTRAINT event_registrations_status_check
    CHECK (status IN ('CONFIRMED','CANCELLED','CANCELLED_BY_ORGANIZER'));
 END IF;
END $$;
COMMIT;
