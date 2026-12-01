package com.forksy.backend.conversation;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateConversationRequest(
		@NotBlank @Size(max = 200) String title,
		@Size(max = 2000) String description,
		@Pattern(regexp = "private|unlisted|public") String visibility,
		@Size(max = 80) String sourceProvider,
		@Size(max = 120) String sourceModel,
		@Size(max = 80) String category,
		@Size(max = 10) List<@NotBlank @Size(max = 40) String> tags,
		@NotEmpty @Size(max = 1000) List<@NotNull @Valid CreateMessageRequest> messages) {
}
