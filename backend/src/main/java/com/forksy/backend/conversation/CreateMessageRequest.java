package com.forksy.backend.conversation;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateMessageRequest(
		@NotBlank @Pattern(regexp = "system|user|assistant|tool") String role,
		@NotNull @Size(min = 1, max = 100000) String content,
		@Pattern(regexp = "text/plain|text/markdown") String contentFormat,
		OffsetDateTime authoredAt) {
}
