package com.forksy.backend;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTests {

	@Container
	private static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@DynamicPropertySource
	static void configureDatabase(DynamicPropertyRegistry registry) {
		registry.add("DB_URL", postgres::getJdbcUrl);
		registry.add("DB_USERNAME", postgres::getUsername);
		registry.add("DB_PASSWORD", postgres::getPassword);
	}

	@Test
	void accountCanRegisterLoginReadProfileAndLogout() throws Exception {
		String email = "User-" + UUID.randomUUID() + "@example.test";
		String normalizedEmail = email.toLowerCase();
		String password = "correct-horse-battery-staple";
		CsrfCookie registerCsrf = csrfCookie();

		mockMvc.perform(post("/api/v1/auth/register")
						.cookie(registerCsrf.cookie())
						.header(registerCsrf.headerName(), registerCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","displayName":"Forksy User","password":"%s"}
								""".formatted(email, password)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value(normalizedEmail))
				.andExpect(jsonPath("$.displayName").value("Forksy User"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());

		String storedPasswordHash = jdbcTemplate.queryForObject(
				"SELECT password_hash FROM user_credentials WHERE email = ?",
				String.class,
				normalizedEmail);
		assertNotNull(storedPasswordHash);
		assertTrue(storedPasswordHash.startsWith("{pbkdf2}"));

		mockMvc.perform(post("/api/v1/auth/register")
						.cookie(registerCsrf.cookie())
						.header(registerCsrf.headerName(), registerCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","displayName":"Duplicate","password":"%s"}
								""".formatted(normalizedEmail, password)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));

		CsrfCookie loginCsrf = csrfCookie();
		MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
						.cookie(loginCsrf.cookie())
						.header(loginCsrf.headerName(), loginCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email.toUpperCase(), password)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(normalizedEmail))
				.andReturn();

		MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
		assertNotNull(session, "Successful login must create a server-side session");

		mockMvc.perform(get("/api/v1/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(normalizedEmail));

		CsrfCookie protectedWriteCsrf = csrfCookie();
		mockMvc.perform(post("/api/v1/conversations")
						.cookie(protectedWriteCsrf.cookie())
						.header(protectedWriteCsrf.headerName(), protectedWriteCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized());

		CsrfCookie logoutCsrf = csrfCookie(session);
		mockMvc.perform(post("/api/v1/auth/logout")
						.session(session)
						.cookie(logoutCsrf.cookie())
						.header(logoutCsrf.headerName(), logoutCsrf.token()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/v1/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void loginLimitsRepeatedAttemptsForTheSameNormalizedEmail() throws Exception {
		String email = "limit-" + UUID.randomUUID() + "@example.test";
		CsrfCookie csrf = csrfCookie();
		for (int attempt = 0; attempt < 10; attempt++) {
			mockMvc.perform(post("/api/v1/auth/login")
							.cookie(csrf.cookie()).header(csrf.headerName(), csrf.token())
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"email":"%s","password":"invalid-login-password"}
									""".formatted(email)))
					.andExpect(status().isUnauthorized());
		}

		mockMvc.perform(post("/api/v1/auth/login")
						.with(request -> {
							request.setRemoteAddr("192.0.2.10");
							return request;
						})
						.cookie(csrf.cookie()).header(csrf.headerName(), csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"invalid-login-password"}
								""".formatted(email.toUpperCase())))
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"));
	}

	@Test
	void registrationRejectsRequestsAfterTheClientLimit() throws Exception {
		String address = "192.0.2.42";
		jdbcTemplate.update("""
				INSERT INTO auth_request_limits (scope, identifier_hash, attempts, expires_at)
				VALUES ('register:client', sha256(convert_to(?, 'UTF8')), 20, CURRENT_TIMESTAMP + INTERVAL '15 minutes')
				""", address);
		CsrfCookie csrf = csrfCookie();
		mockMvc.perform(post("/api/v1/auth/register")
						.with(request -> {
							request.setRemoteAddr(address);
							return request;
						})
						.cookie(csrf.cookie()).header(csrf.headerName(), csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"limited@example.test","displayName":"Limited","password":"long-enough-password"}
								"""))
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists("Retry-After"));
	}

	@Test
	void registrationRequiresCsrfAndRejectsInvalidAccountData() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"person@example.test","displayName":"Person","password":"long-enough-password"}
								"""))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403));

		CsrfCookie csrf = csrfCookie();
		mockMvc.perform(post("/api/v1/auth/register")
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"not-an-email","displayName":" ","password":"short"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	private CsrfCookie csrfCookie() throws Exception {
		return csrfCookie(null);
	}

	private CsrfCookie csrfCookie(MockHttpSession session) throws Exception {
		var request = get("/api/v1/auth/csrf");
		if (session != null) {
			request.session(session);
		}
		MvcResult result = mockMvc.perform(request)
				.andExpect(status().isOk())
				.andReturn();
		var response = objectMapper.readTree(result.getResponse().getContentAsString());
		Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
		assertNotNull(cookie, "CSRF endpoint must issue its double-submit cookie");
		assertTrue(cookie.isHttpOnly(), "The CSRF cookie should not be readable by browser scripts");
		return new CsrfCookie(response.get("token").asString(), response.get("headerName").asString(), cookie);
	}

	private record CsrfCookie(String token, String headerName, Cookie cookie) {
	}
}
