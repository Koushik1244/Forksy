package com.forksy.backend.auth;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class AuthRateLimiter {

	enum Operation {
		LOGIN("login", 60, 10),
		REGISTER("register", 20, 5),
		VERIFICATION("verification", 20, 3),
		RECOVERY("recovery", 20, 3);

		private final String scope;
		private final int clientLimit;
		private final int emailLimit;

		Operation(String scope, int clientLimit, int emailLimit) {
			this.scope = scope;
			this.clientLimit = clientLimit;
			this.emailLimit = emailLimit;
		}
	}

	private final JdbcTemplate jdbcTemplate;

	AuthRateLimiter(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	void check(Operation operation, String clientAddress, String email) {
		checkWindow(operation.scope + ":client", clientAddress, operation.clientLimit);
		checkWindow(operation.scope + ":email", AccountService.normalizeEmail(email), operation.emailLimit);
	}

	private void checkWindow(String scope, String identifier, int limit) {
		Window window = jdbcTemplate.queryForObject(
				"""
				INSERT INTO auth_request_limits (scope, identifier_hash, attempts, expires_at)
				VALUES (?, sha256(convert_to(?, 'UTF8')), 1, CURRENT_TIMESTAMP + INTERVAL '15 minutes')
				ON CONFLICT (scope, identifier_hash) DO UPDATE SET
				    attempts = CASE WHEN auth_request_limits.expires_at <= CURRENT_TIMESTAMP
				        THEN 1 ELSE LEAST(auth_request_limits.attempts + 1, ?) END,
				    expires_at = CASE WHEN auth_request_limits.expires_at <= CURRENT_TIMESTAMP
				        THEN EXCLUDED.expires_at ELSE auth_request_limits.expires_at END
				RETURNING attempts, expires_at
				""",
				(row, rowNumber) -> new Window(row.getInt("attempts"),
						row.getObject("expires_at", OffsetDateTime.class)),
				scope, identifier, limit + 1);
		if (window.attempts() > limit) {
			long seconds = Duration.between(Instant.now(), window.expiresAt().toInstant()).toSeconds();
			throw new RateLimitExceeded(Math.max(1, seconds + 1));
		}
	}

	@Scheduled(initialDelayString = "PT1H", fixedDelayString = "PT1H")
	void purgeExpiredWindows() {
		jdbcTemplate.update("DELETE FROM auth_request_limits WHERE expires_at <= CURRENT_TIMESTAMP");
	}

	private record Window(int attempts, OffsetDateTime expiresAt) {
	}

	static final class RateLimitExceeded extends RuntimeException {
		private final long retryAfterSeconds;

		RateLimitExceeded(long retryAfterSeconds) {
			this.retryAfterSeconds = retryAfterSeconds;
		}

		long retryAfterSeconds() {
			return retryAfterSeconds;
		}
	}
}
