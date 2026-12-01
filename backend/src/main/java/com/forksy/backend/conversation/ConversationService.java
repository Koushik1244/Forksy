package com.forksy.backend.conversation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConversationService {

	private final ConversationRepository conversationRepository;

	ConversationService(ConversationRepository conversationRepository) {
		this.conversationRepository = conversationRepository;
	}

	@Transactional(readOnly = true)
	ConversationDiscoveryResponse listPublicConversations(
			int page,
			int size,
			String query,
			String category,
			List<String> tags,
			String sort) {
		return conversationRepository.listPublicConversations(page, size, query, category, tags, sort);
	}

	@Transactional(readOnly = true)
	OwnedConversationPage listOwnedConversations(UUID ownerId, int page, int size) {
		return conversationRepository.listOwnedConversations(ownerId, page, size);
	}

	@Transactional
	ConversationResponse createDraft(UUID ownerId, CreateConversationRequest request) {
		UUID conversationId = conversationRepository.createDraft(ownerId, request);
		return conversationRepository.findReadable(conversationId, ownerId)
				.orElseThrow(() -> new IllegalStateException("Created conversation could not be loaded"));
	}

	@Transactional
	ConversationResponse updateDraft(UUID conversationId, UUID ownerId, CreateConversationRequest request) {
		if (conversationRepository.updateDraft(conversationId, ownerId, request) == 0) {
			if (!conversationRepository.existsOwnedBy(conversationId, ownerId)) {
				throw new ConversationNotFoundException();
			}
			throw new ConversationConflictException("Conversation cannot be edited", "Only a draft can be edited.");
		}
		return conversationRepository.findReadable(conversationId, ownerId)
				.orElseThrow(() -> new IllegalStateException("Updated conversation could not be loaded"));
	}

	@Transactional
	ConversationResponse fork(UUID sourceId, UUID ownerId) {
		UUID forkId = conversationRepository.createFork(sourceId, ownerId)
				.orElseThrow(ConversationNotFoundException::new);
		return conversationRepository.findReadable(forkId, ownerId)
				.orElseThrow(() -> new IllegalStateException("Created fork could not be loaded"));
	}

	@Transactional
	ConversationResponse publishDraft(UUID conversationId, UUID ownerId) {
		if (conversationRepository.publishDraft(conversationId, ownerId) == 0) {
			if (!conversationRepository.existsOwnedBy(conversationId, ownerId)) {
				throw new ConversationNotFoundException();
			}
			throw new ConversationConflictException("Conversation cannot be published",
					"Only an owned draft containing at least one message can be published.");
		}
		return conversationRepository.findReadable(conversationId, ownerId)
				.orElseThrow(() -> new IllegalStateException("Published conversation could not be loaded"));
	}

	@Transactional
	ConversationResponse unpublishConversation(UUID conversationId, UUID ownerId) {
		if (conversationRepository.unpublishConversation(conversationId, ownerId) == 0) {
			if (!conversationRepository.existsOwnedBy(conversationId, ownerId)) {
				throw new ConversationNotFoundException();
			}
			throw new ConversationConflictException("Conversation cannot be unpublished",
					"Only a published conversation can be returned to a draft.");
		}
		return conversationRepository.findReadable(conversationId, ownerId)
				.orElseThrow(() -> new IllegalStateException("Unpublished conversation could not be loaded"));
	}

	// Evaluate visibility and load messages from the same database snapshot.
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	Optional<ConversationResponse> findReadable(UUID conversationId, UUID viewerId) {
		return conversationRepository.findReadable(conversationId, viewerId);
	}
}
