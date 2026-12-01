package com.forksy.backend.conversation;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ConversationExceptionHandler {

	@ExceptionHandler(ConversationConflictException.class)
	ResponseEntity<ProblemDetail> conversationConflict() {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT,
				"Only an owned draft containing at least one message can be published.");
		problem.setTitle("Conversation cannot be published");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
	}

	@ExceptionHandler(ConversationNotFoundException.class)
	ResponseEntity<ProblemDetail> conversationNotFound() {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.NOT_FOUND,
				"The conversation was not found or is not visible to the current user.");
		problem.setTitle("Conversation not found");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
	}
}
