CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    display_name VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE conversations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL REFERENCES users (id),
    title VARCHAR(200) NOT NULL,
    description TEXT,
    status VARCHAR(16) NOT NULL DEFAULT 'draft'
        CHECK (status IN ('draft', 'published', 'archived')),
    visibility VARCHAR(16) NOT NULL DEFAULT 'private'
        CHECK (visibility IN ('private', 'unlisted', 'public')),
    source_provider VARCHAR(80),
    source_model VARCHAR(120),
    parent_conversation_id UUID REFERENCES conversations (id),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT conversations_published_at_required
        CHECK (status <> 'published' OR published_at IS NOT NULL),
    CONSTRAINT conversations_title_nonblank
        CHECK (title ~ '[^[:space:]]'),
    CONSTRAINT conversations_description_length
        CHECK (description IS NULL OR char_length(description) <= 2000)
);

CREATE TABLE messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    role VARCHAR(16) NOT NULL CHECK (role IN ('system', 'user', 'assistant', 'tool')),
    content TEXT NOT NULL,
    authored_at TIMESTAMPTZ,
    content_format VARCHAR(32) NOT NULL DEFAULT 'text/markdown'
        CHECK (content_format IN ('text/plain', 'text/markdown')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT messages_conversation_position_unique UNIQUE (conversation_id, position),
    CONSTRAINT messages_content_nonempty CHECK (char_length(content) > 0),
    CONSTRAINT messages_content_length CHECK (char_length(content) <= 100000)
);

CREATE INDEX conversations_owner_created_at_idx
    ON conversations (owner_id, created_at DESC);

CREATE INDEX conversations_public_published_at_idx
    ON conversations (published_at DESC, id DESC)
    WHERE status = 'published' AND visibility = 'public';

CREATE INDEX conversations_parent_id_idx
    ON conversations (parent_conversation_id)
    WHERE parent_conversation_id IS NOT NULL;
