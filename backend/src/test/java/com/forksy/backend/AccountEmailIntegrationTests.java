package com.forksy.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest(properties = "forksy.account.email-enabled=true")
@AutoConfigureMockMvc
class AccountEmailIntegrationTests {
	private static final String AUTH_PATH = "/api/v1/auth";
	private static final Pattern TOKEN = Pattern.compile("#token=([A-Za-z0-9_-]{43})");

	@Container
	private static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoBean
	private JavaMailSender mailSender;

	@DynamicPropertySource
	static void configureDatabase(DynamicPropertyRegistry registry) {
		registry.add("DB_URL", postgres::getJdbcUrl);
		registry.add("DB_USERNAME", postgres::getUsername);
		registry.add("DB_PASSWORD", postgres::getPassword);
	}

	@Test
	void emailRegistrationAndPasswordRecoveryUseOneTimeLinksAndRevokeOldSessions() throws Exception {
		String email = "verified-" + UUID.randomUUID() + "@example.test";
		String password = "account-email-test-fixture";
		String newPassword = "updated-account-email-fixture";
		Map<String, String> registration = Map.of("email", email, "displayName", "Email Tester", "password", password);
		Map<String, String> credentials = Map.of("email", email, "password", password);

		String registrationBody = send("/register", registration).andExpect(status().isAccepted())
				.andReturn().getResponse().getContentAsString();
		String duplicateBody = send("/register", registration).andExpect(status().isAccepted())
				.andReturn().getResponse().getContentAsString();
		assertEquals(registrationBody, duplicateBody);
		send("/login", credentials).andExpect(status().isForbidden());
		send("/login", Map.of("email", email, "password", "invalid-password")).andExpect(status().isUnauthorized());

		String verificationToken = mailToken(email, "Verify your Forksy email", 1);
		send("/verify-email", Map.of("token", verificationToken)).andExpect(status().isNoContent());
		send("/verify-email", Map.of("token", verificationToken)).andExpect(status().isBadRequest());
		var login = send("/login", credentials).andExpect(status().isOk()).andReturn();
		MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
		assertNotNull(session);
		mockMvc.perform(get(AUTH_PATH + "/me").session(session)).andExpect(status().isOk());

		String knownAddress = send("/password-reset/request", Map.of("email", email))
				.andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
		String unknownAddress = send("/password-reset/request", Map.of("email", "unknown@example.test"))
				.andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
		assertEquals(knownAddress, unknownAddress);
		String resetToken = mailToken(email, "Reset your Forksy password", 2);
		send("/verify-email", Map.of("token", resetToken)).andExpect(status().isBadRequest());
		send("/password-reset", Map.of("token", resetToken, "password", newPassword))
				.andExpect(status().isNoContent());
		send("/password-reset", Map.of("token", resetToken, "password", password))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get(AUTH_PATH + "/me").session(session)).andExpect(status().isUnauthorized());
		send("/login", credentials).andExpect(status().isUnauthorized());
		send("/login", Map.of("email", email, "password", newPassword)).andExpect(status().isOk());
	}

	private ResultActions send(String path, Map<String, String> body) throws Exception {
		var csrfResponse = mockMvc.perform(get(AUTH_PATH + "/csrf")).andExpect(status().isOk())
				.andReturn().getResponse();
		var csrf = objectMapper.readTree(csrfResponse.getContentAsString());
		return mockMvc.perform(post(AUTH_PATH + path)
				.cookie(csrfResponse.getCookie("XSRF-TOKEN"))
				.header(csrf.get("headerName").asString(), csrf.get("token").asString())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(body)));
	}

	private String mailToken(String email, String subject, int count) {
		ArgumentCaptor<SimpleMailMessage> sentMail = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender, timeout(5000).times(count)).send(sentMail.capture());
		SimpleMailMessage message = sentMail.getValue();
		assertEquals(email, message.getTo()[0]);
		assertEquals(subject, message.getSubject());
		var match = TOKEN.matcher(message.getText());
		assertTrue(match.find(), "The email includes an opaque token in its link");
		return match.group(1);
	}
}
