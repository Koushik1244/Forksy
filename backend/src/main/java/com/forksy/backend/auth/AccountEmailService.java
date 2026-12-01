package com.forksy.backend.auth;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AccountEmailService {
	enum Purpose {
		VERIFY("verify_email", "/verify-email", "Verify your Forksy email", Duration.ofHours(24)),
		RESET("reset_password", "/reset-password", "Reset your Forksy password", Duration.ofMinutes(30));

		private final String databaseValue;
		final String path;
		final String subject;
		private final Duration lifetime;

		Purpose(String databaseValue, String path, String subject, Duration lifetime) {
			this.databaseValue = databaseValue;
			this.path = path;
			this.subject = subject;
			this.lifetime = lifetime;
		}
	}

	record Delivery(String email, Purpose purpose, String token) {
	}

	private final JdbcTemplate jdbcTemplate;
	private final PasswordEncoder passwordEncoder;
	private final ApplicationEventPublisher events;
	private final boolean enabled;
	private final SecureRandom random = new SecureRandom();

	AccountEmailService(
			JdbcTemplate jdbcTemplate,
			PasswordEncoder passwordEncoder,
			ApplicationEventPublisher events,
			@Value("${forksy.account.email-enabled}") boolean enabled) {
		this.jdbcTemplate = jdbcTemplate;
		this.passwordEncoder = passwordEncoder;
		this.events = events;
		this.enabled = enabled;
	}

	boolean enabled() {
		return enabled;
	}

	void requireEnabled() {
		if (!enabled) {
			throw new EmailActionException(HttpStatus.SERVICE_UNAVAILABLE,
					"Email unavailable", "Account email is unavailable on this deployment.");
		}
	}

	void queueRegistrationVerification(UUID userId, String email) {
		if (enabled) issueToken(userId, email, Purpose.VERIFY);
	}

	@Transactional
	void requestEmail(String requestedEmail, Purpose purpose) {
		requireEnabled();
		String email = AccountService.normalizeEmail(requestedEmail);
		jdbcTemplate.query("""
				SELECT user_id, email_verified_at IS NOT NULL AS verified
				FROM user_credentials WHERE email = ?
				""", (row, rowNumber) -> new Recipient(row.getObject("user_id", UUID.class),
				row.getBoolean("verified")), email).stream().findFirst()
				.filter(recipient -> purpose == Purpose.RESET || !recipient.verified())
				.ifPresent(recipient -> issueToken(recipient.id(), email, purpose));
	}

	@Transactional
	void verifyEmail(String token) {
		UUID userId = consumeToken(token, Purpose.VERIFY);
		jdbcTemplate.update("""
				UPDATE user_credentials SET email_verified_at = COALESCE(email_verified_at, CURRENT_TIMESTAMP)
				WHERE user_id = ?
				""", userId);
	}

	@Transactional
	void resetPassword(String token, String password) {
		UUID userId = consumeToken(token, Purpose.RESET);
		jdbcTemplate.update("""
				UPDATE user_credentials
				SET password_hash = ?, credential_version = credential_version + 1,
				    email_verified_at = COALESCE(email_verified_at, CURRENT_TIMESTAMP)
				WHERE user_id = ?
				""", passwordEncoder.encode(password), userId);
	}

	private void issueToken(UUID userId, String email, Purpose purpose) {
		byte[] secret = new byte[32];
		random.nextBytes(secret);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
		jdbcTemplate.update("""
				INSERT INTO account_email_tokens (user_id, purpose, token_hash, expires_at)
				VALUES (?, ?, sha256(convert_to(?, 'UTF8')), ?)
				ON CONFLICT (user_id, purpose) DO UPDATE SET
				    token_hash = EXCLUDED.token_hash, expires_at = EXCLUDED.expires_at
				""", userId, purpose.databaseValue, token, OffsetDateTime.now().plus(purpose.lifetime));
		events.publishEvent(new Delivery(email, purpose, token));
	}

	private UUID consumeToken(String token, Purpose purpose) {
		requireEnabled();
		return jdbcTemplate.query("""
				DELETE FROM account_email_tokens
				WHERE token_hash = sha256(convert_to(?, 'UTF8')) AND purpose = ? AND expires_at > CURRENT_TIMESTAMP
				RETURNING user_id
				""", (row, rowNumber) -> row.getObject("user_id", UUID.class), token, purpose.databaseValue)
				.stream().findFirst().orElseThrow(() -> new EmailActionException(HttpStatus.BAD_REQUEST,
						"Email link unavailable", "This link is invalid or expired. Request a new email."));
	}

	@Scheduled(initialDelayString = "PT1H", fixedDelayString = "PT1H")
	void purgeExpiredTokens() {
		jdbcTemplate.update("DELETE FROM account_email_tokens WHERE expires_at <= CURRENT_TIMESTAMP");
	}

	private record Recipient(UUID id, boolean verified) {
	}
}
