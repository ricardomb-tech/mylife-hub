-- Replace boolean recurring with smart recurrence pattern
ALTER TABLE activities DROP COLUMN recurring;

ALTER TABLE activities
    ADD COLUMN recurrence_pattern VARCHAR(20) NOT NULL DEFAULT 'NONE',
    ADD COLUMN recurrence_end_date DATE,
    ADD COLUMN estimated_minutes INTEGER,
    ADD COLUMN started_at TIMESTAMP,
    ADD COLUMN completed_at TIMESTAMP;
