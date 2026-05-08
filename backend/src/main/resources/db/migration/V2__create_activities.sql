CREATE TYPE activity_category AS ENUM ('WORK', 'PERSONAL', 'HEALTH', 'LEARNING', 'OTHER');
CREATE TYPE activity_priority AS ENUM ('LOW', 'MEDIUM', 'HIGH');
CREATE TYPE activity_status  AS ENUM ('PENDING', 'IN_PROGRESS', 'DONE');

CREATE TABLE activities (
    id             BIGSERIAL        PRIMARY KEY,
    title          VARCHAR(255)     NOT NULL,
    description    TEXT,
    category       VARCHAR(50)      NOT NULL,
    priority       VARCHAR(50)      NOT NULL,
    status         VARCHAR(50)      NOT NULL DEFAULT 'PENDING',
    scheduled_date DATE,
    scheduled_time TIME,
    recurring      BOOLEAN          NOT NULL DEFAULT FALSE,
    user_id        BIGINT           NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at     TIMESTAMP        NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP        NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activities_user_date     ON activities (user_id, scheduled_date);
CREATE INDEX idx_activities_user_status   ON activities (user_id, status);
CREATE INDEX idx_activities_user_category ON activities (user_id, category);
