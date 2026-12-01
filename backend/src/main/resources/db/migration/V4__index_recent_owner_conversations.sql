CREATE INDEX conversations_owner_updated_at_idx
    ON conversations (owner_id, updated_at DESC, id DESC);
