package com.forksy.backend.conversation;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import com.forksy.backend.auth.AccountPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations")
class ConversationController {

	private final ConversationService conversationService;

	ConversationController(ConversationService conversationService) {
		this.conversationService = conversationService;
	}

	@GetMapping
	ResponseEntity<?> listPublicConversations(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String category,
			@RequestParam(name = "tag", required = false)
					List<String> tags,
			@RequestParam(defaultValue = "newest") String sort) {
		if (!isValidDiscoveryRequest(page, size, q, category, tags, sort)) {
			return invalidListingRequest();
		}
		return ResponseEntity.ok(
				conversationService.listPublicConversations(page, size, q, category, tags, sort));
	}

	@GetMapping("/mine")
	ResponseEntity<?> listOwnedConversations(
			@AuthenticationPrincipal AccountPrincipal principal,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		if (!isValidPageRequest(page, size)) {
			return invalidListingRequest();
		}
		return ResponseEntity.ok(conversationService.listOwnedConversations(principal.id(), page, size));
	}

	@PostMapping
	ResponseEntity<ConversationResponse> createDraft(
			@AuthenticationPrincipal AccountPrincipal principal,
			@Valid @RequestBody CreateConversationRequest request) {
		ConversationResponse conversation = conversationService.createDraft(principal.id(), request);
		return ResponseEntity
				.created(URI.create("/api/v1/conversations/" + conversation.id()))
				.body(conversation);
	}

	@PutMapping("/{conversationId}")
	ConversationResponse updateDraft(
			@PathVariable UUID conversationId,
			@AuthenticationPrincipal AccountPrincipal principal,
			@Valid @RequestBody CreateConversationRequest request) {
		return conversationService.updateDraft(conversationId, principal.id(), request);
	}

	@PostMapping("/{conversationId}/fork")
	ResponseEntity<ConversationResponse> forkConversation(
			@PathVariable UUID conversationId,
			@AuthenticationPrincipal AccountPrincipal principal) {
		ConversationResponse fork = conversationService.fork(conversationId, principal.id());
		return ResponseEntity
				.created(URI.create("/api/v1/conversations/" + fork.id()))
				.body(fork);
	}

	@PostMapping("/{conversationId}/publish")
	ConversationResponse publishDraft(
			@PathVariable UUID conversationId,
			@AuthenticationPrincipal AccountPrincipal principal) {
		return conversationService.publishDraft(conversationId, principal.id());
	}

	@PostMapping("/{conversationId}/unpublish")
	ConversationResponse unpublishConversation(
			@PathVariable UUID conversationId,
			@AuthenticationPrincipal AccountPrincipal principal) {
		return conversationService.unpublishConversation(conversationId, principal.id());
	}

	@GetMapping("/{conversationId}")
	ConversationResponse getConversation(
			@PathVariable UUID conversationId,
			@AuthenticationPrincipal AccountPrincipal principal) {
		UUID viewerId = principal == null ? null : principal.id();
		return conversationService.findReadable(conversationId, viewerId)
				.orElseThrow(ConversationNotFoundException::new);
	}

	private static boolean isValidDiscoveryRequest(
			int page,
			int size,
			String query,
			String category,
			List<String> tags,
			String sort) {
		if (!isValidPageRequest(page, size)
				|| query != null && query.length() > 200
				|| category != null && category.length() > 80
				|| tags != null && tags.size() > 10
				|| !("newest".equals(sort) || "most_forked".equals(sort))) {
			return false;
		}
		return tags == null || tags.stream().allMatch(tag ->
				tag != null && !tag.isBlank() && tag.length() <= 40);
	}

	private static boolean isValidPageRequest(int page, int size) {
		return page >= 0 && size >= 1 && size <= 100;
	}

	private static ResponseEntity<ProblemDetail> invalidListingRequest() {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST, "One or more conversation listing parameters are invalid.");
		problem.setTitle("Invalid conversation request");
		return ResponseEntity.badRequest().body(problem);
	}
}
