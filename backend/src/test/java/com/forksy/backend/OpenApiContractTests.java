package com.forksy.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

class OpenApiContractTests {

	@Test
	void contractReferencesAndRequiredSchemaPropertiesAreValid() throws IOException {
		Map<?, ?> document = loadContract();
		assertEquals("3.1.0", document.get("openapi"));

		List<String> references = new ArrayList<>();
		collectReferences(document, references);
		assertTrue(references.size() > 0, "The contract should contain reusable references");
		for (String reference : references) {
			resolveReference(document, reference);
		}

		Map<?, ?> components = asMap(document.get("components"), "components");
		Map<?, ?> schemas = asMap(components.get("schemas"), "components.schemas");
		for (Map.Entry<?, ?> entry : schemas.entrySet()) {
			String schemaName = String.valueOf(entry.getKey());
			Map<?, ?> schema = asMap(entry.getValue(), "schema " + schemaName);
			Object requiredValue = schema.get("required");
			if (requiredValue instanceof Iterable<?> requiredProperties) {
				Map<?, ?> properties = asMap(schema.get("properties"), "properties for " + schemaName);
				for (Object requiredProperty : requiredProperties) {
					assertTrue(requiredProperty instanceof String, "Required property names must be strings");
					assertTrue(properties.containsKey(requiredProperty),
							"Required property is not defined in " + schemaName + ": " + requiredProperty);
				}
			}
		}
	}

	@Test
	void publicReadsAllowAnonymousAccessButMutationsUseAccountSecurity() throws IOException {
		Map<?, ?> document = loadContract();
		Map<?, ?> paths = asMap(document.get("paths"), "paths");
		Map<?, ?> csrfResource = asMap(paths.get("/api/v1/auth/csrf"), "CSRF resource");
		Map<?, ?> registerResource = asMap(paths.get("/api/v1/auth/register"), "registration resource");
		Map<?, ?> loginResource = asMap(paths.get("/api/v1/auth/login"), "login resource");
		Map<?, ?> meResource = asMap(paths.get("/api/v1/auth/me"), "current-account resource");
		Map<?, ?> logoutResource = asMap(paths.get("/api/v1/auth/logout"), "logout resource");
		Map<?, ?> csrfOperation = asMap(csrfResource.get("get"), "CSRF operation");
		Map<?, ?> registerOperation = asMap(registerResource.get("post"), "registration operation");
		Map<?, ?> loginOperation = asMap(loginResource.get("post"), "login operation");
		Map<?, ?> meOperation = asMap(meResource.get("get"), "current-account operation");
		Map<?, ?> logoutOperation = asMap(logoutResource.get("post"), "logout operation");
		Map<?, ?> conversations = asMap(paths.get("/api/v1/conversations"), "conversation collection");
		Map<?, ?> listOperation = asMap(conversations.get("get"), "list operation");
		Map<?, ?> createOperation = asMap(conversations.get("post"), "create operation");
		Map<?, ?> conversationResource = asMap(paths.get("/api/v1/conversations/{conversationId}"),
				"conversation resource");
		Map<?, ?> readOperation = asMap(conversationResource.get("get"), "read operation");
		Map<?, ?> publishResource = asMap(
				paths.get("/api/v1/conversations/{conversationId}/publish"),
				"publish resource");
		Map<?, ?> publishOperation = asMap(publishResource.get("post"), "publish operation");
		Map<?, ?> unpublishResource = asMap(
				paths.get("/api/v1/conversations/{conversationId}/unpublish"), "unpublish resource");
		Map<?, ?> unpublishOperation = asMap(unpublishResource.get("post"), "unpublish operation");
		Map<?, ?> updateOperation = asMap(conversationResource.get("put"), "draft update operation");
		Map<?, ?> forkResource = asMap(
				paths.get("/api/v1/conversations/{conversationId}/fork"),
				"fork resource");
		Map<?, ?> forkOperation = asMap(forkResource.get("post"), "fork operation");

		assertEquals(List.of(), csrfOperation.get("security"));
		assertEquals(List.of(), registerOperation.get("security"));
		assertEquals(List.of(), loginOperation.get("security"));
		assertTrue(!meOperation.containsKey("security"), "Current-account lookup must require the session cookie");
		assertTrue(!logoutOperation.containsKey("security"), "Logout must require the session cookie");
		assertAllowsAnonymousAndCookieAuth(listOperation);
		assertAllowsAnonymousAndCookieAuth(readOperation);
		assertTrue(!createOperation.containsKey("security"),
				"Draft creation should inherit the API's cookie-authenticated-by-default security");
		assertTrue(!publishOperation.containsKey("security"),
				"Publishing should inherit the API's cookie-authenticated-by-default security");
		assertTrue(!unpublishOperation.containsKey("security"),
				"Unpublishing should inherit the API's cookie-authenticated-by-default security");
		assertTrue(!updateOperation.containsKey("security"),
				"Draft updates should inherit the API's cookie-authenticated-by-default security");
		assertTrue(!forkOperation.containsKey("security"),
				"Fork creation should inherit the API's cookie-authenticated-by-default security");
		assertCsrfHeaderRequired(registerOperation);
		assertCsrfHeaderRequired(loginOperation);
		assertCsrfHeaderRequired(logoutOperation);
		assertCsrfHeaderRequired(publishOperation);
		assertCsrfHeaderRequired(unpublishOperation);
		assertCsrfHeaderRequired(updateOperation);
		assertCsrfHeaderRequired(forkOperation);
	}

	@Test
	void transcriptValidationAndPublicDiscoveryRulesAreSpecified() throws IOException {
		Map<?, ?> document = loadContract();
		Map<?, ?> paths = asMap(document.get("paths"), "paths");
		Map<?, ?> conversations = asMap(paths.get("/api/v1/conversations"), "conversation collection");
		Map<?, ?> listOperation = asMap(conversations.get("get"), "public discovery operation");
		List<?> parameters = (List<?>) listOperation.get("parameters");
		Map<?, ?> page = queryParameter(parameters, "page");
		Map<?, ?> pageSchema = asMap(page.get("schema"), "page schema");
		assertEquals(0, pageSchema.get("default"));
		assertEquals(0, pageSchema.get("minimum"));
		Map<?, ?> size = queryParameter(parameters, "size");
		Map<?, ?> sizeSchema = asMap(size.get("schema"), "size schema");
		assertEquals(20, sizeSchema.get("default"));
		assertEquals(1, sizeSchema.get("minimum"));
		assertEquals(100, sizeSchema.get("maximum"));
		Map<?, ?> sort = queryParameter(parameters, "sort");
		assertEquals(List.of("newest", "most_forked"),
				asMap(sort.get("schema"), "sort schema").get("enum"));
		Map<?, ?> tag = queryParameter(parameters, "tag");
		assertEquals(true, tag.get("explode"));

		Map<?, ?> components = asMap(document.get("components"), "components");
		Map<?, ?> schemas = asMap(components.get("schemas"), "schemas");
		Map<?, ?> createConversation = asMap(schemas.get("CreateConversationRequest"), "create request");
		Map<?, ?> createConversationProperties = asMap(createConversation.get("properties"),
				"create request properties");
		Map<?, ?> messages = asMap(createConversationProperties.get("messages"), "messages request property");
		assertEquals(1, messages.get("minItems"));
		assertEquals(1000, messages.get("maxItems"));

		Map<?, ?> createMessage = asMap(schemas.get("CreateMessageRequest"), "create message request");
		Map<?, ?> createMessageProperties = asMap(createMessage.get("properties"), "create message properties");
		Map<?, ?> roles = asMap(createMessageProperties.get("role"), "message role");
		assertEquals(List.of("system", "user", "assistant", "tool"), roles.get("enum"));
		Map<?, ?> content = asMap(createMessageProperties.get("content"), "message content");
		assertEquals(1, content.get("minLength"));
		assertEquals(100000, content.get("maxLength"));

		Map<?, ?> formats = asMap(createMessageProperties.get("contentFormat"), "message content format");
		assertEquals(List.of("text/plain", "text/markdown"), formats.get("enum"));
	}

	private static Map<?, ?> queryParameter(List<?> parameters, String name) {
		return parameters.stream()
				.map(parameter -> asMap(parameter, "query parameter"))
				.filter(parameter -> name.equals(parameter.get("name")))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Missing query parameter: " + name));
	}

	private static Map<?, ?> loadContract() throws IOException {
		try (InputStream input = new ClassPathResource("openapi.yaml").getInputStream()) {
			Object parsed = new Yaml(new SafeConstructor(new LoaderOptions())).load(input);
			return asMap(parsed, "OpenAPI document");
		}
	}

	private static void collectReferences(Object value, List<String> references) {
		if (value instanceof Map<?, ?> map) {
			Object reference = map.get("$ref");
			if (reference instanceof String referenceValue) {
				references.add(referenceValue);
			}
			map.values().forEach(child -> collectReferences(child, references));
		} else if (value instanceof Iterable<?> values) {
			values.forEach(child -> collectReferences(child, references));
		}
	}

	private static void resolveReference(Map<?, ?> document, String reference) {
		assertTrue(reference.startsWith("#/"), "Only internal contract references are expected: " + reference);
		Object current = document;
		for (String segment : reference.substring(2).split("/")) {
			Map<?, ?> currentMap = asMap(current, "reference target " + reference);
			String key = segment.replace("~1", "/").replace("~0", "~");
			assertTrue(currentMap.containsKey(key), "Unresolved contract reference: " + reference);
			current = currentMap.get(key);
		}
		assertNotNull(current, "Contract reference resolves to null: " + reference);
	}

	private static void assertAllowsAnonymousAndCookieAuth(Map<?, ?> operation) {
		Object securityValue = operation.get("security");
		assertTrue(securityValue instanceof Iterable<?>, "Operation must explicitly define its security options");
		Iterable<?> securityOptions = (Iterable<?>) securityValue;
		boolean allowsAnonymous = false;
		boolean allowsCookieAuth = false;
		for (Object option : securityOptions) {
			Map<?, ?> scheme = asMap(option, "security option");
			allowsAnonymous |= scheme.isEmpty();
			allowsCookieAuth |= scheme.containsKey("cookieAuth");
		}
		assertTrue(allowsAnonymous, "Public read operation must allow anonymous access");
		assertTrue(allowsCookieAuth, "Authenticated owner access must remain supported");
	}

	private static void assertCsrfHeaderRequired(Map<?, ?> operation) {
		Object parametersValue = operation.get("parameters");
		assertTrue(parametersValue instanceof Iterable<?>, "State-changing auth operation must define CSRF input");
		boolean hasCsrfParameter = false;
		for (Object parameter : (Iterable<?>) parametersValue) {
			Map<?, ?> parameterMap = asMap(parameter, "operation parameter");
			hasCsrfParameter |= "#/components/parameters/CsrfToken".equals(parameterMap.get("$ref"));
		}
		assertTrue(hasCsrfParameter, "State-changing auth operation must reference the CSRF header parameter");
	}

	private static Map<?, ?> asMap(Object value, String description) {
		if (!(value instanceof Map<?, ?> map)) {
			throw new AssertionError(description + " must be a mapping");
		}
		return map;
	}
}
