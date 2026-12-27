ALTER TABLE citizens
    DROP CONSTRAINT citizens_account_role_check;

ALTER TABLE citizens
    ADD CONSTRAINT citizens_account_role_check
        CHECK (account_role IN ('CITIZEN', 'ADMIN', 'STAFF'));

ALTER TABLE civic_reports
    ADD COLUMN assigned_staff_id UUID REFERENCES citizens (id);

ALTER TABLE report_status_history
    ADD COLUMN event_type VARCHAR(32) NOT NULL DEFAULT 'STATUS_CHANGED',
    ADD COLUMN visibility VARCHAR(16) NOT NULL DEFAULT 'PUBLIC'
        CHECK (visibility IN ('PUBLIC', 'INTERNAL')),
    ADD COLUMN photo_storage_key VARCHAR(80) UNIQUE,
    ADD COLUMN photo_content_type VARCHAR(32),
    ADD COLUMN photo_file_size BIGINT;

UPDATE report_status_history
SET event_type = CASE
    WHEN message = 'Report submitted' THEN 'SUBMITTED'
    WHEN status = 'RESOLVED' THEN 'RESOLUTION'
    ELSE 'STATUS_CHANGED'
END;
