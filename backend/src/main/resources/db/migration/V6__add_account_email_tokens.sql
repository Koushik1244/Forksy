ALTER TABLE user_credentials
    ADD COLUMN email_verified_at TIMESTAMPTZ,
    ADD COLUMN credential_version INTEGER NOT NULL DEFAULT 0;

CREATE TABLE account_email_tokens (
    user_id UUID NOT NULL REFERENCES user_credentials (user_id) ON DELETE CASCADE,
    purpose VARCHAR(16) NOT NULL CHECK (purpose IN ('verify_email', 'reset_password')),
    token_hash BYTEA NOT NULL UNIQUE CHECK (octet_length(token_hash) = 32),
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, purpose)
);

CREATE INDEX account_email_tokens_expires_idx ON account_email_tokens (expires_at);
