package com.forksy.backend.auth;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AccountResponse(UUID id, String email, String displayName, OffsetDateTime createdAt, boolean moderator) {
}
