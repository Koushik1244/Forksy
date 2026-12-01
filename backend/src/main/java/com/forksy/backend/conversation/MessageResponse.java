package com.forksy.backend.conversation;

import java.time.OffsetDateTime;
import java.util.UUID;

public record MessageResponse(
		UUID id,
		int position,
		String role,
		String content,
		String contentFormat,
		OffsetDateTime authoredAt,
		OffsetDateTime createdAt) {
}
