package com.forksy.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AccountEmailController {
	private static final String TOKEN_PATTERN = "[A-Za-z0-9_-]{43}";
	private final AccountEmailService accountEmails;
	private final AuthRateLimiter rateLimiter;

	AccountEmailController(AccountEmailService accountEmails, AuthRateLimiter rateLimiter) {
		this.accountEmails = accountEmails;
		this.rateLimiter = rateLimiter;
	}

	@GetMapping("/email-options")
	EmailOptions emailOptions() {
		return new EmailOptions(accountEmails.enabled());
	}

	@PostMapping("/verify-email/request")
	ResponseEntity<Void> requestVerification(@Valid @RequestBody EmailRequest request, HttpServletRequest httpRequest) {
		accountEmails.requireEnabled();
		rateLimiter.check(AuthRateLimiter.Operation.VERIFICATION, httpRequest.getRemoteAddr(), request.email());
		accountEmails.requestEmail(request.email(), AccountEmailService.Purpose.VERIFY);
		return ResponseEntity.accepted().build();
	}

	@PostMapping("/verify-email")
	ResponseEntity<Void> verify(@Valid @RequestBody TokenRequest request) {
		accountEmails.verifyEmail(request.token());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/password-reset/request")
	ResponseEntity<Void> requestPasswordReset(@Valid @RequestBody EmailRequest request, HttpServletRequest httpRequest) {
		accountEmails.requireEnabled();
		rateLimiter.check(AuthRateLimiter.Operation.RECOVERY, httpRequest.getRemoteAddr(), request.email());
		accountEmails.requestEmail(request.email(), AccountEmailService.Purpose.RESET);
		return ResponseEntity.accepted().build();
	}

	@PostMapping("/password-reset")
	ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetRequest request) {
		accountEmails.resetPassword(request.token(), request.password());
		return ResponseEntity.noContent().build();
	}

	record EmailOptions(boolean enabled) {
	}

	record EmailRequest(@NotBlank @Email @Size(max = 254) String email) {
	}

	record TokenRequest(@NotBlank @Pattern(regexp = TOKEN_PATTERN) String token) {
	}

	record ResetRequest(
			@NotBlank @Pattern(regexp = TOKEN_PATTERN) String token,
			@NotBlank @Size(min = 12, max = 128) String password) {
	}
}
