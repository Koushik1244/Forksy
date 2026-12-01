CREATE EXTENSION IF NOT EXISTS pg_trgm;

ALTER TABLE conversations
    ADD COLUMN category VARCHAR(80),
    ADD CONSTRAINT conversations_category_nonblank
        CHECK (category IS NULL OR category ~ '[^[:space:]]');

CREATE TABLE conversation_tags (
    conversation_id UUID NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    tag VARCHAR(40) NOT NULL CHECK (tag ~ '[^[:space:]]'),
    PRIMARY KEY (conversation_id, tag)
);

CREATE INDEX conversation_tags_tag_conversation_idx
    ON conversation_tags (tag, conversation_id);

CREATE INDEX conversations_public_category_idx
    ON conversations (category, published_at DESC, id DESC)
    WHERE status = 'published' AND visibility = 'public';

CREATE INDEX conversations_public_title_trgm_idx
    ON conversations USING GIN (title gin_trgm_ops)
    WHERE status = 'published' AND visibility = 'public';

CREATE INDEX conversations_public_description_trgm_idx
    ON conversations USING GIN (description gin_trgm_ops)
    WHERE status = 'published' AND visibility = 'public';
