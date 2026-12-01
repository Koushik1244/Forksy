CREATE TABLE user_credentials (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT user_credentials_email_nonblank CHECK (char_length(btrim(email)) > 0),
    CONSTRAINT user_credentials_email_normalized CHECK (email = lower(btrim(email)))
);

CREATE UNIQUE INDEX user_credentials_email_unique_idx
    ON user_credentials (email);
