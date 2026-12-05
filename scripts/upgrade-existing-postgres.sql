-- Run once against an EXISTING student_club database before starting this branch.
-- Back up your database first. New/empty databases do not need this script.
BEGIN;
ALTER TABLE IF EXISTS meetings ADD COLUMN IF NOT EXISTS version BIGINT DEFAULT 0;
UPDATE meetings SET version = 0 WHERE version IS NULL;
ALTER TABLE IF EXISTS app_users DROP CONSTRAINT IF EXISTS app_users_role_check;
ALTER TABLE IF EXISTS app_users ADD CONSTRAINT app_users_role_check
 CHECK (role IN ('CLUB_HEAD','MEMBER','ROOM_COORDINATOR','CANDIDATE','FINANCE_STAFF'));
COMMIT;
