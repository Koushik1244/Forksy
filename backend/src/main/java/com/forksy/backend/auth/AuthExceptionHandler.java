package com.forksy.backend.auth;

import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class AuthExceptionHandler {
	@ExceptionHandler(EmailActionException.class)
	ResponseEntity<ProblemDetail> emailActionFailed(EmailActionException exception) {
		return problem(exception.status(), exception.title(), exception.getMessage());
	}

	@ExceptionHandler(AuthRateLimiter.RateLimitExceeded.class)
	ResponseEntity<ProblemDetail> rateLimitExceeded(AuthRateLimiter.RateLimitExceeded exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.TOO_MANY_REQUESTS, "There have been too many attempts. Wait a few minutes and try again.");
		problem.setTitle("Too many requests");
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				.header(HttpHeaders.RETRY_AFTER, Long.toString(exception.retryAfterSeconds()))
				.body(problem);
	}


	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	ResponseEntity<ProblemDetail> emailAlreadyRegistered() {
		return problem(HttpStatus.CONFLICT, "Account already exists", "An account with this email already exists.");
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ProblemDetail> authenticationFailed() {
		return problem(HttpStatus.UNAUTHORIZED, "Authentication failed", "The email or password is incorrect.");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ProblemDetail> requestValidationFailed(MethodArgumentNotValidException exception) {
		String detail = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.distinct()
				.collect(Collectors.joining("; "));
		return problem(HttpStatus.BAD_REQUEST, "Invalid request", detail);
	}

	private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return ResponseEntity.status(status).body(problem);
	}
}
