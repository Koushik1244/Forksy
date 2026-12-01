ALTER TABLE user_credentials ADD COLUMN is_moderator BOOLEAN NOT NULL DEFAULT false;

CREATE TABLE conversation_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID NOT NULL REFERENCES conversations (id),
    reporter_id UUID NOT NULL REFERENCES users (id),
    reported_title VARCHAR(200) NOT NULL,
    reason VARCHAR(16) NOT NULL CHECK (reason IN ('privacy', 'spam', 'harassment', 'other')),
    notes VARCHAR(1000),
    outcome VARCHAR(16) CHECK (outcome IN ('dismiss', 'archive')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMPTZ,
    resolved_by UUID REFERENCES users (id),
    CHECK ((outcome IS NULL AND resolved_at IS NULL AND resolved_by IS NULL)
        OR (outcome IS NOT NULL AND resolved_at IS NOT NULL AND resolved_by IS NOT NULL))
);

CREATE UNIQUE INDEX conversation_reports_open_reporter_idx
    ON conversation_reports (conversation_id, reporter_id) WHERE outcome IS NULL;

CREATE INDEX conversation_reports_open_created_idx
    ON conversation_reports (created_at, id) WHERE outcome IS NULL;
