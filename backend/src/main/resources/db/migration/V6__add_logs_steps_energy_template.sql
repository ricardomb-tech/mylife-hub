-- Sprint 2: Activity Log (audit trail + completion notes)
CREATE TABLE activity_logs (
    id          BIGSERIAL   PRIMARY KEY,
    activity_id BIGINT      NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL,
    from_status VARCHAR(20),
    to_status   VARCHAR(20),
    note        TEXT,
    created_at  TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_logs_activity ON activity_logs(activity_id);
CREATE INDEX idx_activity_logs_user     ON activity_logs(user_id, created_at DESC);

-- Sprint 3: Sub-tasks (checklist per activity)
CREATE TABLE activity_steps (
    id          BIGSERIAL    PRIMARY KEY,
    activity_id BIGINT       NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    description VARCHAR(500) NOT NULL,
    completed   BOOLEAN      NOT NULL DEFAULT FALSE,
    position    INTEGER      NOT NULL DEFAULT 0,
    completed_at TIMESTAMP,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_steps_activity ON activity_steps(activity_id, position);

-- Sprint 5: Energy tracking + projectId FK (preparación Fase 2) + template flag
ALTER TABLE activities
    ADD COLUMN energy_level VARCHAR(10),
    ADD COLUMN project_id   BIGINT,
    ADD COLUMN is_template  BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_activities_template ON activities(user_id, is_template);