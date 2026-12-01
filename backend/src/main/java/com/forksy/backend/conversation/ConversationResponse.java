package com.forksy.backend.conversation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ConversationResponse(
		UUID id,
		UUID ownerId,
		String ownerDisplayName,
		String title,
		String description,
		String status,
		String visibility,
		String sourceProvider,
		String sourceModel,
		String category,
		List<String> tags,
		List<MessageResponse> messages,
		OffsetDateTime createdAt,
		OffsetDateTime updatedAt,
		OffsetDateTime publishedAt,
		UUID parentConversationId) {
}
