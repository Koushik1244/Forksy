CREATE TABLE auth_request_limits (
    scope VARCHAR(32) NOT NULL,
    identifier_hash BYTEA NOT NULL CHECK (octet_length(identifier_hash) = 32),
    attempts INTEGER NOT NULL CHECK (attempts > 0),
    expires_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (scope, identifier_hash)
);

CREATE INDEX auth_request_limits_expires_idx ON auth_request_limits (expires_at);
