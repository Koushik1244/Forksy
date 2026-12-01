package com.forksy.backend.conversation;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
class ConversationRepository {

	private static final String CONVERSATION_COLUMNS = """
			SELECT c.id, c.owner_id, u.display_name AS owner_display_name,
			       c.title, c.description, c.status, c.visibility,
			       c.source_provider, c.source_model, c.category,
			       c.created_at, c.updated_at,
			       c.published_at, c.parent_conversation_id
			FROM conversations c
			JOIN users u ON u.id = c.owner_id
			WHERE c.id = ?
			""";
	private static final RowMapper<ConversationRow> CONVERSATION_ROW_MAPPER =
			ConversationRepository::mapConversation;
	private static final RowMapper<MessageResponse> MESSAGE_ROW_MAPPER =
			ConversationRepository::mapMessage;

	private final JdbcTemplate jdbcTemplate;

	ConversationRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	UUID createDraft(UUID ownerId, CreateConversationRequest request) {
		UUID conversationId = jdbcTemplate.queryForObject(
				"""
				INSERT INTO conversations (
					owner_id, title, description, visibility, source_provider, source_model, category
				)
				VALUES (?, ?, ?, ?, ?, ?, ?)
				RETURNING id
				""",
				UUID.class,
				ownerId,
				request.title(),
				request.description(),
				request.visibility() == null ? "private" : request.visibility(),
				request.sourceProvider(),
				request.sourceModel(),
				normalizeCategory(request.category()));

		insertMessages(conversationId, request.messages());
		insertTags(conversationId, normalizeTags(request.tags()));
		return conversationId;
	}

	int updateDraft(UUID conversationId, UUID ownerId, CreateConversationRequest request) {
		int updated = jdbcTemplate.update(
				"""
				UPDATE conversations
				SET title = ?, description = ?, visibility = ?, source_provider = ?,
				    source_model = ?, category = ?, updated_at = CURRENT_TIMESTAMP
				WHERE id = ? AND owner_id = ? AND status = 'draft'
				""",
				request.title(),
				request.description(),
				request.visibility() == null ? "private" : request.visibility(),
				request.sourceProvider(),
				request.sourceModel(),
				normalizeCategory(request.category()),
				conversationId,
				ownerId);
		if (updated == 0) {
			return 0;
		}

		jdbcTemplate.update("DELETE FROM messages WHERE conversation_id = ?", conversationId);
		jdbcTemplate.update("DELETE FROM conversation_tags WHERE conversation_id = ?", conversationId);
		insertMessages(conversationId, request.messages());
		insertTags(conversationId, normalizeTags(request.tags()));
		return updated;
	}

	Optional<UUID> createFork(UUID sourceId, UUID ownerId) {
		List<UUID> createdIds = jdbcTemplate.query(
				"""
				INSERT INTO conversations (
					owner_id, title, description, visibility, source_provider, source_model,
					parent_conversation_id, category
				)
				SELECT ?, title, description, visibility, source_provider, source_model, id, category
				FROM conversations
				WHERE id = ? AND status = 'published'
				  AND visibility IN ('public', 'unlisted')
				FOR SHARE
				RETURNING id
				""",
				(resultSet, rowNumber) -> resultSet.getObject("id", UUID.class),
				ownerId,
				sourceId);
		if (createdIds.isEmpty()) {
			return Optional.empty();
		}

		UUID forkId = createdIds.get(0);
		jdbcTemplate.update(
				"""
				INSERT INTO messages (
					conversation_id, position, role, content, authored_at, content_format
				)
				SELECT ?, position, role, content, authored_at, content_format
				FROM messages
				WHERE conversation_id = ?
				ORDER BY position ASC
				""",
				forkId,
				sourceId);
		jdbcTemplate.update(
				"""
				INSERT INTO conversation_tags (conversation_id, tag)
				SELECT ?, tag
				FROM conversation_tags
				WHERE conversation_id = ?
				""",
				forkId,
				sourceId);
		return Optional.of(forkId);
	}

	int publishDraft(UUID conversationId, UUID ownerId) {
		return jdbcTemplate.update(
				"""
				UPDATE conversations
				SET status = 'published', published_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
				WHERE id = ? AND owner_id = ? AND status = 'draft'
				  AND EXISTS (
				      SELECT 1 FROM messages m WHERE m.conversation_id = conversations.id
				  )
				""",
				conversationId,
				ownerId);
	}

	int unpublishConversation(UUID conversationId, UUID ownerId) {
		return jdbcTemplate.update(
				"""
				UPDATE conversations
				SET status = 'draft', published_at = NULL, updated_at = CURRENT_TIMESTAMP
				WHERE id = ? AND owner_id = ? AND status = 'published'
				""",
				conversationId,
				ownerId);
	}

	boolean existsOwnedBy(UUID conversationId, UUID ownerId) {
		Boolean exists = jdbcTemplate.queryForObject(
				"SELECT EXISTS (SELECT 1 FROM conversations WHERE id = ? AND owner_id = ?)",
				Boolean.class,
				conversationId,
				ownerId);
		return Boolean.TRUE.equals(exists);
	}

	Optional<ConversationResponse> findReadable(UUID conversationId, UUID viewerId) {
		String accessRule = viewerId == null
				? "AND c.status = 'published' AND c.visibility IN ('public', 'unlisted')"
				: """
				  AND (
				      (c.status = 'published' AND c.visibility IN ('public', 'unlisted'))
				      OR c.owner_id = ?
				  )
				  """;
		Object[] parameters = viewerId == null
				? new Object[] { conversationId }
				: new Object[] { conversationId, viewerId };

		return jdbcTemplate.query(
						CONVERSATION_COLUMNS + " " + accessRule,
						CONVERSATION_ROW_MAPPER,
						parameters)
				.stream()
				.findFirst()
				.map(conversation -> toResponse(
						conversation,
						findTags(conversation.id()),
						findMessages(conversation.id())));
	}

	ConversationDiscoveryResponse listPublicConversations(
			int page,
			int size,
			String query,
			String category,
			List<String> tags,
			String sort) {
		QueryCriteria criteria = publicConversationCriteria(query, category, tags);
		long totalElements = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM conversations c " + criteria.whereClause(),
				Long.class,
				criteria.parameters().toArray());
		long offset = Math.multiplyExact((long) page, size);
		List<Object> pageParameters = new ArrayList<>(criteria.parameters());
		pageParameters.add(size);
		pageParameters.add(offset);

		String orderBy = switch (sort) {
			case "newest" -> "c.published_at DESC, c.id DESC";
			case "most_forked" -> "fork_count DESC, c.published_at DESC, c.id DESC";
			default -> throw new IllegalArgumentException("Unsupported conversation sort: " + sort);
		};
		List<ConversationCardResponse> items = jdbcTemplate.query(
				"""
				SELECT c.id, c.title, c.description, c.owner_id, u.display_name AS owner_display_name,
				       c.source_provider, c.source_model, c.category,
				       (SELECT COUNT(*) FROM messages m WHERE m.conversation_id = c.id) AS message_count,
				       (SELECT COUNT(*) FROM conversations f
				        WHERE f.parent_conversation_id = c.id
				          AND f.status = 'published' AND f.visibility = 'public') AS fork_count,
				       COALESCE(
				           (SELECT array_agg(ct.tag ORDER BY ct.tag)
				            FROM conversation_tags ct WHERE ct.conversation_id = c.id),
				           ARRAY[]::varchar[]
				       ) AS tags,
				       c.created_at, c.published_at
				FROM conversations c
				JOIN users u ON u.id = c.owner_id
				""" + criteria.whereClause() + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?",
				ConversationRepository::mapConversationCard,
				pageParameters.toArray());

		ConversationDiscoveryResponse.Facets facets = new ConversationDiscoveryResponse.Facets(
				findPublicCategories(),
				findPublicTags());
		long totalPages = totalElements == 0 ? 0 : 1 + (totalElements - 1) / size;
		return new ConversationDiscoveryResponse(items, page, size, totalElements, totalPages, facets);
	}

	OwnedConversationPage listOwnedConversations(UUID ownerId, int page, int size) {
		long totalElements = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM conversations WHERE owner_id = ?", Long.class, ownerId);
		long totalPages = totalElements == 0 ? 0 : 1 + (totalElements - 1) / size;
		List<OwnedConversationPage.Item> items = jdbcTemplate.query(
				"""
				SELECT id, title, status, visibility, updated_at, parent_conversation_id
				FROM conversations
				WHERE owner_id = ?
				ORDER BY updated_at DESC, id DESC
				LIMIT ? OFFSET ?
				""",
				(row, rowNumber) -> new OwnedConversationPage.Item(
						row.getObject("id", UUID.class),
						row.getString("title"),
						row.getString("status"),
						row.getString("visibility"),
						row.getObject("updated_at", OffsetDateTime.class),
						row.getObject("parent_conversation_id", UUID.class)),
				ownerId, size, (long) page * size);
		return new OwnedConversationPage(items, page, size, totalElements, totalPages);
	}

	private QueryCriteria publicConversationCriteria(String query, String category, List<String> tags) {
		StringBuilder whereClause = new StringBuilder(
				"WHERE c.status = 'published' AND c.visibility = 'public'");
		List<Object> parameters = new ArrayList<>();
		String normalizedQuery = query == null ? "" : query.trim();
		if (!normalizedQuery.isEmpty()) {
			whereClause.append(" AND (c.title ILIKE ? OR COALESCE(c.description, '') ILIKE ?)");
			String searchPattern = "%" + normalizedQuery + "%";
			parameters.add(searchPattern);
			parameters.add(searchPattern);
		}

		String normalizedCategory = normalizeCategory(category);
		if (normalizedCategory != null) {
			whereClause.append(" AND c.category = ?");
			parameters.add(normalizedCategory);
		}

		for (String tag : normalizeTags(tags)) {
			whereClause.append("""
					 AND EXISTS (
					     SELECT 1 FROM conversation_tags selected_tag
					     WHERE selected_tag.conversation_id = c.id AND selected_tag.tag = ?
					 )
					""");
			parameters.add(tag);
		}
		return new QueryCriteria(whereClause.toString(), List.copyOf(parameters));
	}

	private List<String> findPublicCategories() {
		return jdbcTemplate.queryForList(
				"""
				SELECT DISTINCT category
				FROM conversations
				WHERE status = 'published' AND visibility = 'public' AND category IS NOT NULL
				ORDER BY category
				""",
				String.class);
	}

	private List<String> findPublicTags() {
		return jdbcTemplate.queryForList(
				"""
				SELECT DISTINCT ct.tag
				FROM conversation_tags ct
				JOIN conversations c ON c.id = ct.conversation_id
				WHERE c.status = 'published' AND c.visibility = 'public'
				ORDER BY ct.tag
				""",
				String.class);
	}

	private List<String> findTags(UUID conversationId) {
		return jdbcTemplate.queryForList(
				"SELECT tag FROM conversation_tags WHERE conversation_id = ? ORDER BY tag",
				String.class,
				conversationId);
	}

	private List<MessageResponse> findMessages(UUID conversationId) {
		return jdbcTemplate.query(
				"""
				SELECT id, position, role, content, content_format, authored_at, created_at
				FROM messages
				WHERE conversation_id = ?
				ORDER BY position ASC
				""",
				MESSAGE_ROW_MAPPER,
				conversationId);
	}

	private void insertMessages(UUID conversationId, List<CreateMessageRequest> messages) {
		jdbcTemplate.batchUpdate(
				"""
				INSERT INTO messages (
					conversation_id, position, role, content, authored_at, content_format
				)
				VALUES (?, ?, ?, ?, ?, ?)
				""",
				new BatchPreparedStatementSetter() {
					@Override
					public void setValues(PreparedStatement statement, int index) throws SQLException {
						CreateMessageRequest message = messages.get(index);
						statement.setObject(1, conversationId);
						statement.setInt(2, index);
						statement.setString(3, message.role());
						statement.setString(4, message.content());
						if (message.authoredAt() == null) {
							statement.setNull(5, Types.TIMESTAMP_WITH_TIMEZONE);
						} else {
							statement.setObject(5, message.authoredAt());
						}
						statement.setString(6,
								message.contentFormat() == null ? "text/markdown" : message.contentFormat());
					}

					@Override
					public int getBatchSize() {
						return messages.size();
					}
				});
	}

	private void insertTags(UUID conversationId, List<String> tags) {
		if (tags.isEmpty()) {
			return;
		}
		jdbcTemplate.batchUpdate(
				"INSERT INTO conversation_tags (conversation_id, tag) VALUES (?, ?)",
				new BatchPreparedStatementSetter() {
					@Override
					public void setValues(PreparedStatement statement, int index) throws SQLException {
						statement.setObject(1, conversationId);
						statement.setString(2, tags.get(index));
					}

					@Override
					public int getBatchSize() {
						return tags.size();
					}
				});
	}

	private static ConversationResponse toResponse(
			ConversationRow conversation,
			List<String> tags,
			List<MessageResponse> messages) {
		return new ConversationResponse(
				conversation.id(),
				conversation.ownerId(),
				conversation.ownerDisplayName(),
				conversation.title(),
				conversation.description(),
				conversation.status(),
				conversation.visibility(),
				conversation.sourceProvider(),
				conversation.sourceModel(),
				conversation.category(),
				tags,
				messages,
				conversation.createdAt(),
				conversation.updatedAt(),
				conversation.publishedAt(),
				conversation.parentConversationId());
	}

	private static ConversationCardResponse mapConversationCard(ResultSet resultSet, int rowNumber)
			throws SQLException {
		java.sql.Array sqlTags = resultSet.getArray("tags");
		List<String> tags = sqlTags == null
				? List.of()
				: Arrays.stream((Object[]) sqlTags.getArray())
						.map(String.class::cast)
						.toList();
		return new ConversationCardResponse(
				resultSet.getObject("id", UUID.class),
				resultSet.getString("title"),
				resultSet.getString("description"),
				new ConversationCardResponse.Creator(
						resultSet.getObject("owner_id", UUID.class),
						resultSet.getString("owner_display_name")),
				resultSet.getString("source_provider"),
				resultSet.getString("source_model"),
				resultSet.getLong("message_count"),
				resultSet.getLong("fork_count"),
				resultSet.getString("category"),
				tags,
				resultSet.getObject("created_at", OffsetDateTime.class),
				resultSet.getObject("published_at", OffsetDateTime.class));
	}

	private static ConversationRow mapConversation(ResultSet resultSet, int rowNumber) throws SQLException {
		return new ConversationRow(
				resultSet.getObject("id", UUID.class),
				resultSet.getObject("owner_id", UUID.class),
				resultSet.getString("owner_display_name"),
				resultSet.getString("title"),
				resultSet.getString("description"),
				resultSet.getString("status"),
				resultSet.getString("visibility"),
				resultSet.getString("source_provider"),
				resultSet.getString("source_model"),
				resultSet.getString("category"),
				resultSet.getObject("created_at", OffsetDateTime.class),
				resultSet.getObject("updated_at", OffsetDateTime.class),
				resultSet.getObject("published_at", OffsetDateTime.class),
				resultSet.getObject("parent_conversation_id", UUID.class));
	}

	private static String normalizeCategory(String category) {
		if (category == null || category.isBlank()) {
			return null;
		}
		return category.trim().toLowerCase(Locale.ROOT);
	}

	private static List<String> normalizeTags(List<String> tags) {
		if (tags == null || tags.isEmpty()) {
			return List.of();
		}
		return tags.stream()
				.map(tag -> tag.trim().toLowerCase(Locale.ROOT))
				.distinct()
				.sorted()
				.toList();
	}

	private static MessageResponse mapMessage(ResultSet resultSet, int rowNumber) throws SQLException {
		return new MessageResponse(
				resultSet.getObject("id", UUID.class),
				resultSet.getInt("position"),
				resultSet.getString("role"),
				resultSet.getString("content"),
				resultSet.getString("content_format"),
				resultSet.getObject("authored_at", OffsetDateTime.class),
				resultSet.getObject("created_at", OffsetDateTime.class));
	}

	private record ConversationRow(
			UUID id,
			UUID ownerId,
			String ownerDisplayName,
			String title,
			String description,
			String status,
			String visibility,
			String sourceProvider,
			String sourceModel,
			String category,
			OffsetDateTime createdAt,
			OffsetDateTime updatedAt,
			OffsetDateTime publishedAt,
			UUID parentConversationId) {
	}

	private record QueryCriteria(String whereClause, List<Object> parameters) {
	}
}
