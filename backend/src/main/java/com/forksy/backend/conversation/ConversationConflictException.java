package com.forksy.backend.conversation;

class ConversationConflictException extends RuntimeException {
	private final String title;

	ConversationConflictException(String title, String detail) {
		super(detail);
		this.title = title;
	}

	String title() {
		return title;
	}
}
