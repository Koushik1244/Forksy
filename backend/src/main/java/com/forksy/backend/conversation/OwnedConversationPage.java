package com.forksy.backend.conversation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

record OwnedConversationPage(
		List<Item> items,
		int page,
		int size,
		long totalElements,
		long totalPages) {

	record Item(
			UUID id,
			String title,
			String status,
			String visibility,
			OffsetDateTime updatedAt,
			UUID parentConversationId) {
	}
}
