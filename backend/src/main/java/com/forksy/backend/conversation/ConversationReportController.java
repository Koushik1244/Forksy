package com.forksy.backend.conversation;

import java.util.UUID;

import com.forksy.backend.auth.AccountPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class ConversationReportController {
	private final ConversationReportService reports;

	ConversationReportController(ConversationReportService reports) {
		this.reports = reports;
	}

	@PostMapping("/api/v1/conversations/{conversationId}/reports")
	ResponseEntity<Void> reportConversation(
			@PathVariable UUID conversationId,
			@AuthenticationPrincipal AccountPrincipal principal,
			@Valid @RequestBody ReportRequest request) {
		reports.report(conversationId, principal.id(), request.reason(), request.notes());
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/api/v1/moderation/reports")
	ConversationReportService.ReportPage listReports(
			@AuthenticationPrincipal AccountPrincipal principal,
			@RequestParam(defaultValue = "0") int page) {
		if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative.");
		return reports.listOpen(principal.id(), page);
	}

	@PostMapping("/api/v1/moderation/reports/{reportId}/resolve")
	ResponseEntity<Void> resolveReport(
			@PathVariable UUID reportId,
			@AuthenticationPrincipal AccountPrincipal principal,
			@Valid @RequestBody ResolutionRequest request) {
		reports.resolve(reportId, principal.id(), request.outcome());
		return ResponseEntity.noContent().build();
	}

	record ReportRequest(@NotBlank @Pattern(regexp = "privacy|spam|harassment|other") String reason,
			@Size(max = 1000) String notes) {
	}

	record ResolutionRequest(@NotBlank @Pattern(regexp = "dismiss|archive") String outcome) {
	}
}
