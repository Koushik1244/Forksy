package com.forksy.backend.conversation;

import java.util.List;

public record ConversationDiscoveryResponse(
		List<ConversationCardResponse> items,
		int page,
		int size,
		long totalElements,
		long totalPages,
		Facets facets) {

	public record Facets(List<String> categories, List<String> tags) {
	}
}
