package com.forksy.backend.conversation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ConversationCardResponse(
		UUID id,
		String title,
		String description,
		Creator creator,
		String sourceProvider,
		String sourceModel,
		long messageCount,
		long forkCount,
		String category,
		List<String> tags,
		OffsetDateTime createdAt,
		OffsetDateTime publishedAt) {

	public record Creator(UUID id, String displayName) {
	}
}
