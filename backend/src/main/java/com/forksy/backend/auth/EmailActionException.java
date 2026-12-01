package com.forksy.backend.auth;

import org.springframework.http.HttpStatus;

class EmailActionException extends RuntimeException {
	private final HttpStatus status;
	private final String title;

	EmailActionException(HttpStatus status, String title, String detail) {
		super(detail);
		this.status = status;
		this.title = title;
	}

	HttpStatus status() {
		return status;
	}

	String title() {
		return title;
	}
}
