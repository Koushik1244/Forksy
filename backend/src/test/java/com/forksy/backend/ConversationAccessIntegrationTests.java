package com.forksy.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.Cookie;

import com.forksy.backend.auth.AccountPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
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
class ConversationAccessIntegrationTests {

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
	void conversationReadsRespectOwnerAndPublicationVisibility() throws Exception {
		MockHttpSession ownerSession = authenticatedSession("owner@example.test", "Owner");
		MockHttpSession otherSession = authenticatedSession("other@example.test", "Other");
		CsrfCookie csrf = csrfCookie(ownerSession);

		MvcResult createResult = mockMvc.perform(post("/api/v1/conversations")
						.session(ownerSession)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"A public draft","visibility":"public","messages":[
								  {"role":"user","content":"same message"},
								  {"role":"user","content":"same message"}
								]}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("draft"))
				.andExpect(jsonPath("$.visibility").value("public"))
				.andExpect(jsonPath("$.ownerDisplayName").value("Owner"))
				.andExpect(jsonPath("$.messages[0].position").value(0))
				.andExpect(jsonPath("$.messages[1].position").value(1))
				.andReturn();
		UUID conversationId = UUID.fromString(
				objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asString());

		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(ownerSession))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(otherSession))
				.andExpect(status().isNotFound());

		CsrfCookie otherCsrf = csrfCookie(otherSession);
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/publish", conversationId)
						.session(otherSession)
						.cookie(otherCsrf.cookie())
						.header(otherCsrf.headerName(), otherCsrf.token()))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/publish", conversationId)
						.session(ownerSession)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("published"))
				.andExpect(jsonPath("$.publishedAt").isNotEmpty());
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/publish", conversationId)
						.session(ownerSession)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token()))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));

		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.visibility").value("public"));
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(otherSession))
				.andExpect(status().isOk());

		setPublication(conversationId, "unlisted", "published");
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.visibility").value("unlisted"));
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(otherSession))
				.andExpect(status().isOk());

		setPublication(conversationId, "private", "published");
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(ownerSession))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(otherSession))
				.andExpect(status().isNotFound());

		setPublication(conversationId, "public", "archived");
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId)
						.session(ownerSession))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId))
				.andExpect(status().isNotFound());
	}

	@Test
	void forksCopySourceIntoIndependentEditableDraftsAndPreserveLineage() throws Exception {
		MockHttpSession sourceOwner = authenticatedSession("source@example.test", "Source Owner");
		MockHttpSession forker = authenticatedSession("forker@example.test", "Forker");
		CsrfCookie sourceCsrf = csrfCookie(sourceOwner);
		CsrfCookie forkerCsrf = csrfCookie(forker);

		MvcResult sourceResult = mockMvc.perform(post("/api/v1/conversations")
						.session(sourceOwner)
						.cookie(sourceCsrf.cookie())
						.header(sourceCsrf.headerName(), sourceCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Source conversation","description":"Original record",
								 "visibility":"public","sourceProvider":"Example AI","sourceModel":"model-a",
								 "category":"Research","tags":["Python","security"],
								 "messages":[
								   {"role":"user","content":"Original question","contentFormat":"text/plain"},
								   {"role":"assistant","content":"Original answer","contentFormat":"text/markdown"}
								 ]}
								"""))
				.andExpect(status().isCreated())
				.andReturn();
		UUID sourceId = UUID.fromString(
				objectMapper.readTree(sourceResult.getResponse().getContentAsString()).get("id").asString());

		mockMvc.perform(post("/api/v1/conversations/{conversationId}/publish", sourceId)
						.session(sourceOwner)
						.cookie(sourceCsrf.cookie())
						.header(sourceCsrf.headerName(), sourceCsrf.token()))
				.andExpect(status().isOk());

		MvcResult firstForkResult = mockMvc.perform(post("/api/v1/conversations/{conversationId}/fork", sourceId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNotEmpty())
				.andExpect(jsonPath("$.ownerDisplayName").value("Forker"))
				.andExpect(jsonPath("$.status").value("draft"))
				.andExpect(jsonPath("$.visibility").value("public"))
				.andExpect(jsonPath("$.parentConversationId").value(sourceId.toString()))
				.andExpect(jsonPath("$.sourceProvider").value("Example AI"))
				.andExpect(jsonPath("$.sourceModel").value("model-a"))
				.andExpect(jsonPath("$.category").value("research"))
				.andExpect(jsonPath("$.tags[0]").value("python"))
				.andExpect(jsonPath("$.tags[1]").value("security"))
				.andExpect(jsonPath("$.messages[0].content").value("Original question"))
				.andExpect(jsonPath("$.messages[1].position").value(1))
				.andReturn();
		UUID firstForkId = UUID.fromString(
				objectMapper.readTree(firstForkResult.getResponse().getContentAsString()).get("id").asString());
		assertNotEquals(sourceId, firstForkId);

		mockMvc.perform(get("/api/v1/conversations/{conversationId}", sourceId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Source conversation"))
				.andExpect(jsonPath("$.messages[0].content").value("Original question"));

		mockMvc.perform(put("/api/v1/conversations/{conversationId}", firstForkId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Edited fork","visibility":"public",
								 "sourceProvider":"Example AI","sourceModel":"model-a",
								 "messages":[{"role":"user","content":"A revised question"}]}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Edited fork"))
				.andExpect(jsonPath("$.parentConversationId").value(sourceId.toString()))
				.andExpect(jsonPath("$.messages[0].content").value("A revised question"));
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", sourceId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Source conversation"))
				.andExpect(jsonPath("$.messages[1].content").value("Original answer"));

		mockMvc.perform(put("/api/v1/conversations/{conversationId}", firstForkId)
						.session(sourceOwner)
						.cookie(sourceCsrf.cookie())
						.header(sourceCsrf.headerName(), sourceCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Unauthorized change","messages":[{"role":"user","content":"No"}]}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(post("/api/v1/conversations/{conversationId}/publish", firstForkId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token()))
				.andExpect(status().isOk());
		mockMvc.perform(put("/api/v1/conversations/{conversationId}", firstForkId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Published changes are rejected",
								 "messages":[{"role":"user","content":"No"}]}
								"""))
				.andExpect(status().isConflict());

		MvcResult secondForkResult = mockMvc.perform(post(
						"/api/v1/conversations/{conversationId}/fork",
						firstForkId)
						.session(sourceOwner)
						.cookie(sourceCsrf.cookie())
						.header(sourceCsrf.headerName(), sourceCsrf.token()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.parentConversationId").value(firstForkId.toString()))
				.andExpect(jsonPath("$.sourceProvider").value("Example AI"))
				.andExpect(jsonPath("$.messages[0].content").value("A revised question"))
				.andReturn();
		UUID secondForkId = UUID.fromString(
				objectMapper.readTree(secondForkResult.getResponse().getContentAsString()).get("id").asString());

		mockMvc.perform(get("/api/v1/conversations/{conversationId}", firstForkId)
						.session(forker))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.parentConversationId").value(sourceId.toString()))
				.andExpect(jsonPath("$.title").value("Edited fork"));
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", secondForkId)
						.session(sourceOwner))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.parentConversationId").value(firstForkId.toString()));

		MvcResult draftSourceResult = mockMvc.perform(post("/api/v1/conversations")
						.session(sourceOwner)
						.cookie(sourceCsrf.cookie())
						.header(sourceCsrf.headerName(), sourceCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Unpublished source","messages":[
								  {"role":"user","content":"Not forkable yet"}
								]}
								"""))
				.andExpect(status().isCreated())
				.andReturn();
		UUID draftId = UUID.fromString(
				objectMapper.readTree(draftSourceResult.getResponse().getContentAsString()).get("id").asString());
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/fork", draftId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token()))
				.andExpect(status().isNotFound());

		setPublication(sourceId, "unlisted", "published");
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/fork", sourceId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.parentConversationId").value(sourceId.toString()));

		setPublication(sourceId, "private", "published");
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/fork", sourceId)
						.session(forker)
						.cookie(forkerCsrf.cookie())
						.header(forkerCsrf.headerName(), forkerCsrf.token()))
				.andExpect(status().isNotFound());
	}

	@Test
	void invalidConversationPayloadIsRejected() throws Exception {
		MockHttpSession session = authenticatedSession("author@example.test", "Author");
		CsrfCookie csrf = csrfCookie(session);

		mockMvc.perform(post("/api/v1/conversations")
						.session(session)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Invalid transcript","visibility":"listed","messages":[
								  {"role":"unknown","content":""}
								]}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));
	}

	@Test
	void publicDiscoverySearchFiltersAndPaginatesWithoutExposingHiddenConversations() throws Exception {
		MockHttpSession ownerSession = authenticatedSession("discover-owner@example.test", "Discover Owner");
		CsrfCookie csrf = csrfCookie(ownerSession);

		UUID researchId = createConversation(
				ownerSession,
				csrf,
				"Discovery-Marker Research guide",
				"Needle in the public description",
				"Research",
				List.of("Python", "security"),
				"public");
		publishConversation(ownerSession, csrf, researchId);
		UUID writingId = createConversation(
				ownerSession,
				csrf,
				"Discovery-Marker Writing guide",
				"Another public result",
				"Writing",
				List.of("writing"),
				"public");
		publishConversation(ownerSession, csrf, writingId);

		UUID unlistedId = createConversation(
				ownerSession,
				csrf,
				"Discovery-Marker Hidden unlisted needle",
				"Unlisted secret description",
				"Unlisted shelf",
				List.of("unlisted-secret"),
				"unlisted");
		publishConversation(ownerSession, csrf, unlistedId);
		UUID privateId = createConversation(
				ownerSession,
				csrf,
				"Discovery-Marker Hidden private needle",
				"Private secret description",
				"Private shelf",
				List.of("private-secret"),
				"private");
		publishConversation(ownerSession, csrf, privateId);
		createConversation(
				ownerSession,
				csrf,
				"Discovery-Marker Hidden draft needle",
				"Draft secret description",
				"Draft shelf",
				List.of("draft-secret"),
				"public");

		MvcResult firstPage = mockMvc.perform(get("/api/v1/conversations")
						.param("q", "DISCOVERY-MARKER")
						.param("page", "0")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].messages").doesNotExist())
				.andReturn();
		MvcResult secondPage = mockMvc.perform(get("/api/v1/conversations")
						.param("q", "discovery-marker")
						.param("page", "1")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andReturn();
		mockMvc.perform(get("/api/v1/conversations")
						.param("q", "discovery-marker")
						.param("page", "2")
						.param("size", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.items.length()").value(0))
				.andReturn();

		var firstCard = objectMapper.readTree(firstPage.getResponse().getContentAsString())
				.get("items").get(0);
		var secondCard = objectMapper.readTree(secondPage.getResponse().getContentAsString())
				.get("items").get(0);
		assertTrue(List.of(researchId.toString(), writingId.toString())
				.contains(firstCard.get("id").asString()));
		assertTrue(List.of(researchId.toString(), writingId.toString())
				.contains(secondCard.get("id").asString()));
		assertNotEquals(firstCard.get("id").asString(), secondCard.get("id").asString());
		assertEquals("Discover Owner", firstCard.get("creator").get("displayName").asString());
		assertEquals("Example provider", firstCard.get("sourceProvider").asString());
		assertEquals(1, firstCard.get("messageCount").asInt());
		assertNotNull(firstCard.get("createdAt"));
		assertNotNull(firstCard.get("publishedAt"));

		var publicFacets = objectMapper.readTree(firstPage.getResponse().getContentAsString()).get("facets");
		assertTrue(publicFacets.get("categories").toString().contains("research"));
		assertTrue(publicFacets.get("categories").toString().contains("writing"));
		assertFalse(publicFacets.toString().contains("secret"));
		assertFalse(publicFacets.toString().contains("shelf"));

		mockMvc.perform(get("/api/v1/conversations")
						.param("q", "Needle")
						.param("category", "RESEARCH")
						.param("tag", "PYTHON")
						.param("tag", "SECURITY"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].id").value(researchId.toString()))
				.andExpect(jsonPath("$.items[0].category").value("research"))
				.andExpect(jsonPath("$.items[0].tags[0]").value("python"))
				.andExpect(jsonPath("$.items[0].tags[1]").value("security"));

		mockMvc.perform(get("/api/v1/conversations")
						.param("tag", "python")
						.param("tag", "writing"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
		mockMvc.perform(get("/api/v1/conversations").param("q", "unlisted secret description"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
		mockMvc.perform(get("/api/v1/conversations").param("q", "private secret description"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void publicDiscoverySortsByPublicationAndPublicForkCount() throws Exception {
		MockHttpSession ownerSession = authenticatedSession("popular-owner@example.test", "Popular Owner");
		MockHttpSession forker = authenticatedSession("popular-forker@example.test", "Popular Forker");
		CsrfCookie ownerCsrf = csrfCookie(ownerSession);
		CsrfCookie forkerCsrf = csrfCookie(forker);

		UUID mostForkedId = createConversation(
				ownerSession,
				ownerCsrf,
				"Phase5 Popular conversation",
				"Popular record",
				"phase5-popular",
				List.of("popular"),
				"public");
		publishConversation(ownerSession, ownerCsrf, mostForkedId);
		UUID newerId = createConversation(
				ownerSession,
				ownerCsrf,
				"Phase5 Recent conversation",
				"Recent record",
				"phase5-popular",
				List.of("popular"),
				"public");
		publishConversation(ownerSession, ownerCsrf, newerId);

		UUID firstPublicFork = forkConversation(forker, forkerCsrf, mostForkedId, true);
		UUID secondPublicFork = forkConversation(forker, forkerCsrf, mostForkedId, true);
		UUID newerPublicFork = forkConversation(forker, forkerCsrf, newerId, true);
		forkConversation(forker, forkerCsrf, newerId, false);

		setPublishedAt(mostForkedId, "2025-01-04T00:00:00Z");
		setPublishedAt(newerId, "2025-01-05T00:00:00Z");
		setPublishedAt(firstPublicFork, "2025-01-02T00:00:00Z");
		setPublishedAt(secondPublicFork, "2025-01-01T00:00:00Z");
		setPublishedAt(newerPublicFork, "2025-01-03T00:00:00Z");

		mockMvc.perform(get("/api/v1/conversations")
						.param("category", "phase5-popular")
						.param("sort", "most_forked")
						.param("size", "100"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].id").value(mostForkedId.toString()))
				.andExpect(jsonPath("$.items[0].forkCount").value(2))
				.andExpect(jsonPath("$.items[1].id").value(newerId.toString()))
				.andExpect(jsonPath("$.items[1].forkCount").value(1));

		mockMvc.perform(get("/api/v1/conversations")
						.param("category", "phase5-popular")
						.param("sort", "newest")
						.param("size", "100"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].id").value(newerId.toString()))
				.andExpect(jsonPath("$.items[1].id").value(mostForkedId.toString()));
	}

	@Test
	void invalidDiscoveryParametersAreRejected() throws Exception {
		mockMvc.perform(get("/api/v1/conversations").param("size", "101"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/v1/conversations").param("sort", "oldest"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void reportsArePrivateAndOnlyVerifiedModeratorsCanArchiveAReportedRecord() throws Exception {
		MockHttpSession author = authenticatedSession("report-author@example.test", "Report Author");
		MockHttpSession reporter = authenticatedSession("report-reader@example.test", "Report Reader");
		MockHttpSession moderator = authenticatedSession("report-mod@example.test", "Moderator");
		UUID moderatorId = ((AccountPrincipal) ((SecurityContextImpl) moderator.getAttribute(
				HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)).getAuthentication().getPrincipal()).id();
		jdbcTemplate.update("""
				INSERT INTO user_credentials (user_id, email, password_hash, is_moderator)
				VALUES (?, 'report-mod@example.test', 'fixture', true)
				""", moderatorId);
		CsrfCookie authorCsrf = csrfCookie(author);
		CsrfCookie reporterCsrf = csrfCookie(reporter);
		CsrfCookie moderatorCsrf = csrfCookie(moderator);
		UUID id = createConversation(author, authorCsrf, "Reported record", null, null, List.of(), "public");
		String reportPath = "/api/v1/conversations/{conversationId}/reports";
		String queuePath = "/api/v1/moderation/reports";
		String request = """
				{"reason":"privacy","notes":"Please check this test record."}
				""";
		mockMvc.perform(post(reportPath, id).session(reporter)
						.cookie(reporterCsrf.cookie()).header(reporterCsrf.headerName(), reporterCsrf.token())
						.contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isNotFound());
		publishConversation(author, authorCsrf, id);
		for (int attempt = 0; attempt < 2; attempt++) {
			mockMvc.perform(post(reportPath, id).session(reporter)
							.cookie(reporterCsrf.cookie()).header(reporterCsrf.headerName(), reporterCsrf.token())
							.contentType(MediaType.APPLICATION_JSON).content(request))
					.andExpect(status().isNoContent());
		}
		mockMvc.perform(get(queuePath)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(queuePath).session(reporter)).andExpect(status().isForbidden());
		mockMvc.perform(get(queuePath).session(moderator)).andExpect(status().isForbidden());
		jdbcTemplate.update("UPDATE user_credentials SET email_verified_at = CURRENT_TIMESTAMP WHERE user_id = ?", moderatorId);
		MvcResult queue = mockMvc.perform(get(queuePath).session(moderator))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].conversationId").value(id.toString()))
				.andExpect(jsonPath("$.items[0].reason").value("privacy"))
				.andExpect(jsonPath("$.items[0].reporterId").doesNotExist())
				.andReturn();
		String reportId = objectMapper.readTree(queue.getResponse().getContentAsString()).get("items").get(0).get("id").asString();
		String resolvePath = queuePath + "/{reportId}/resolve";
		mockMvc.perform(post(resolvePath, reportId).session(reporter)
						.cookie(reporterCsrf.cookie()).header(reporterCsrf.headerName(), reporterCsrf.token())
						.contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"archive\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(post(resolvePath, reportId).session(moderator)
						.cookie(moderatorCsrf.cookie()).header(moderatorCsrf.headerName(), moderatorCsrf.token())
						.contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"archive\"}"))
				.andExpect(status().isNoContent());
		mockMvc.perform(get(queuePath).session(moderator)).andExpect(jsonPath("$.items.length()").value(0));
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", id)).andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/conversations/{conversationId}", id).session(author))
				.andExpect(jsonPath("$.status").value("archived"));
		mockMvc.perform(get("/api/v1/conversations").param("q", "Reported record"))
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void onlyOwnerCanUnpublishAndTheRecordBecomesAnEditableDraft() throws Exception {
		MockHttpSession owner = authenticatedSession("unpublish-owner@example.test", "Unpublish Owner");
		MockHttpSession reader = authenticatedSession("unpublish-reader@example.test", "Unpublish Reader");
		CsrfCookie ownerCsrf = csrfCookie(owner);
		CsrfCookie readerCsrf = csrfCookie(reader);
		String title = "Unpublish example transcript";
		UUID id = createConversation(owner, ownerCsrf, title, null, null, List.of(), "public");
		publishConversation(owner, ownerCsrf, id);
		UUID forkId = forkConversation(reader, readerCsrf, id, true);
		String unpublishPath = "/api/v1/conversations/{conversationId}/unpublish";
		String detailPath = "/api/v1/conversations/{conversationId}";

		mockMvc.perform(post(unpublishPath, id).session(reader)
						.cookie(readerCsrf.cookie()).header(readerCsrf.headerName(), readerCsrf.token()))
				.andExpect(status().isNotFound());
		mockMvc.perform(post(unpublishPath, id).session(owner))
				.andExpect(status().isForbidden());
		mockMvc.perform(post(unpublishPath, id).session(owner)
						.cookie(ownerCsrf.cookie()).header(ownerCsrf.headerName(), ownerCsrf.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("draft"))
				.andExpect(jsonPath("$.visibility").value("public"))
				.andExpect(jsonPath("$.publishedAt").doesNotExist())
				.andExpect(jsonPath("$.messages.length()").value(1));
		mockMvc.perform(get(detailPath, id)).andExpect(status().isNotFound());
		mockMvc.perform(get(detailPath, id).session(reader)).andExpect(status().isNotFound());
		mockMvc.perform(get(detailPath, forkId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.parentConversationId").value(id.toString()));
		mockMvc.perform(get("/api/v1/conversations").param("q", title))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].id").value(forkId.toString()));
		mockMvc.perform(post(unpublishPath, id).session(owner)
						.cookie(ownerCsrf.cookie()).header(ownerCsrf.headerName(), ownerCsrf.token()))
				.andExpect(status().isConflict());
		mockMvc.perform(put(detailPath, id).session(owner)
						.cookie(ownerCsrf.cookie()).header(ownerCsrf.headerName(), ownerCsrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Revised title","visibility":"public","messages":[
								  {"role":"user","content":"A revised message"}
								]}
								"""))
				.andExpect(status().isOk());
		publishConversation(owner, ownerCsrf, id);
		mockMvc.perform(get(detailPath, id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Revised title"));
	}

	@Test
	void ownedListingIncludesDraftsPublicationsAndForksButExcludesOtherAccounts() throws Exception {
		MockHttpSession owner = authenticatedSession("listing-owner@example.test", "Listing Owner");
		MockHttpSession other = authenticatedSession("listing-other@example.test", "Other Owner");
		CsrfCookie ownerCsrf = csrfCookie(owner);
		CsrfCookie otherCsrf = csrfCookie(other);
		UUID draftId = createConversation(owner, ownerCsrf, "Owner draft", null, null, List.of(), "private");
		UUID publicId = createConversation(owner, ownerCsrf, "Owner public", null, null, List.of(), "public");
		publishConversation(owner, ownerCsrf, publicId);
		UUID forkId = forkConversation(owner, ownerCsrf, publicId, false);
		UUID otherId = createConversation(other, otherCsrf, "Other public", null, null, List.of(), "public");
		publishConversation(other, otherCsrf, otherId);

		String path = "/api/v1/conversations/mine";
		mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
		mockMvc.perform(get(path).session(owner).param("size", "0"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get(path).session(owner).param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.items[0].id").value(forkId.toString()))
				.andExpect(jsonPath("$.items[0].parentConversationId").value(publicId.toString()))
				.andExpect(jsonPath("$.items[0].messages").doesNotExist())
				.andExpect(jsonPath("$.items[1].id").value(publicId.toString()))
				.andExpect(jsonPath("$.items[1].status").value("published"));
		mockMvc.perform(get(path).session(owner).param("size", "2").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].id").value(draftId.toString()))
				.andExpect(jsonPath("$.items[0].status").value("draft"));
		mockMvc.perform(get(path).session(other))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.items[0].id").value(otherId.toString()));
	}

	private UUID createConversation(
			MockHttpSession session,
			CsrfCookie csrf,
			String title,
			String description,
			String category,
			List<String> tags,
			String visibility) throws Exception {
		Map<String, Object> request = new HashMap<>();
		request.put("title", title);
		request.put("description", description);
		request.put("visibility", visibility);
		request.put("sourceProvider", "Example provider");
		request.put("sourceModel", "model-test");
		request.put("category", category);
		request.put("tags", tags);
		request.put("messages", List.of(Map.of("role", "user", "content", "Transcript must not be listed.")));

		MvcResult result = mockMvc.perform(post("/api/v1/conversations")
						.session(session)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated())
				.andReturn();
		return UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asString());
	}

	private void publishConversation(MockHttpSession session, CsrfCookie csrf, UUID conversationId)
			throws Exception {
		mockMvc.perform(post("/api/v1/conversations/{conversationId}/publish", conversationId)
						.session(session)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token()))
				.andExpect(status().isOk());
	}

	private UUID forkConversation(
			MockHttpSession session,
			CsrfCookie csrf,
			UUID sourceId,
			boolean publish) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/conversations/{conversationId}/fork", sourceId)
						.session(session)
						.cookie(csrf.cookie())
						.header(csrf.headerName(), csrf.token()))
				.andExpect(status().isCreated())
				.andReturn();
		UUID forkId = UUID.fromString(objectMapper.readTree(result.getResponse().getContentAsString())
				.get("id").asString());
		if (publish) {
			publishConversation(session, csrf, forkId);
		}
		return forkId;
	}

	private void setPublishedAt(UUID conversationId, String publishedAt) {
		jdbcTemplate.update(
				"UPDATE conversations SET published_at = ? WHERE id = ?",
				OffsetDateTime.parse(publishedAt),
				conversationId);
	}

	private void setPublication(UUID conversationId, String visibility, String state) {
		jdbcTemplate.update(
				"""
				UPDATE conversations
				SET status = ?, visibility = ?, published_at = CURRENT_TIMESTAMP
				WHERE id = ?
				""",
				state,
				visibility,
				conversationId);
	}

	private MockHttpSession authenticatedSession(String email, String displayName) {
		UUID accountId = jdbcTemplate.queryForObject(
				"INSERT INTO users (display_name) VALUES (?) RETURNING id",
				UUID.class,
				displayName);
		AccountPrincipal principal = new AccountPrincipal(accountId, email, displayName, "{pbkdf2}test-hash", true, 0);
		var authentication = UsernamePasswordAuthenticationToken.authenticated(
				principal,
				null,
				principal.getAuthorities());
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(
				HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
				new SecurityContextImpl(authentication));
		return session;
	}

	private CsrfCookie csrfCookie(MockHttpSession session) throws Exception {
		MvcResult result = mockMvc.perform(get("/api/v1/auth/csrf").session(session))
				.andExpect(status().isOk())
				.andReturn();
		var response = objectMapper.readTree(result.getResponse().getContentAsString());
		Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
		assertNotNull(cookie, "CSRF endpoint must issue its double-submit cookie");
		return new CsrfCookie(response.get("token").asString(), response.get("headerName").asString(), cookie);
	}

	private record CsrfCookie(String token, String headerName, Cookie cookie) {
	}
}
