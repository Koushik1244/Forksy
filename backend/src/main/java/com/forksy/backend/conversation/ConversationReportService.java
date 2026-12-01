package com.forksy.backend.conversation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConversationReportService {
	private static final int PAGE_SIZE = 20;
	private final JdbcTemplate jdbcTemplate;

	ConversationReportService(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Transactional
	void report(UUID conversationId, UUID reporterId, String reason, String notes) {
		String title = jdbcTemplate.queryForList("""
				SELECT title FROM conversations WHERE id = ? AND status = 'published'
				AND visibility IN ('public', 'unlisted') FOR SHARE
				""", String.class, conversationId).stream().findFirst().orElseThrow(ConversationNotFoundException::new);
		jdbcTemplate.update("""
				INSERT INTO conversation_reports (conversation_id, reporter_id, reported_title, reason, notes)
				VALUES (?, ?, ?, ?, ?)
				ON CONFLICT (conversation_id, reporter_id) WHERE outcome IS NULL DO NOTHING
				""", conversationId, reporterId, title, reason, notes == null || notes.isBlank() ? null : notes.strip());
	}

	@Transactional(readOnly = true)
	ReportPage listOpen(UUID moderatorId, int page) {
		requireModerator(moderatorId);
		List<Report> rows = jdbcTemplate.query("""
				SELECT id, conversation_id, reported_title, reason, notes, created_at
				FROM conversation_reports WHERE outcome IS NULL
				ORDER BY created_at, id LIMIT ? OFFSET ?
				""", (row, rowNumber) -> new Report(row.getObject("id", UUID.class),
				row.getObject("conversation_id", UUID.class), row.getString("reported_title"),
				row.getString("reason"), row.getString("notes"), row.getObject("created_at", OffsetDateTime.class)),
				PAGE_SIZE + 1, (long) page * PAGE_SIZE);
		boolean hasNext = rows.size() > PAGE_SIZE;
		return new ReportPage(rows.subList(0, Math.min(rows.size(), PAGE_SIZE)), hasNext);
	}

	@Transactional
	void resolve(UUID reportId, UUID moderatorId, String outcome) {
		requireModerator(moderatorId);
		UUID conversationId = jdbcTemplate.queryForList("""
				SELECT c.id FROM conversations c JOIN conversation_reports r ON r.conversation_id = c.id
				WHERE r.id = ? FOR UPDATE OF c
				""", UUID.class, reportId).stream().findFirst().orElseThrow(ConversationNotFoundException::new);
		int updated = jdbcTemplate.update("""
				UPDATE conversation_reports SET outcome = ?, resolved_by = ?, resolved_at = CURRENT_TIMESTAMP
				WHERE id = ? AND outcome IS NULL
				""", outcome, moderatorId, reportId);
		if (updated == 0) {
			throw new ConversationConflictException("Report already resolved", "Reload the queue to see open reports.");
		}
		if (outcome.equals("archive")) {
			jdbcTemplate.update("""
					UPDATE conversations SET status = 'archived', updated_at = CURRENT_TIMESTAMP
					WHERE id = ? AND status <> 'archived'
					""", conversationId);
		}
	}

	private void requireModerator(UUID id) {
		Boolean allowed = jdbcTemplate.queryForObject("""
				SELECT EXISTS (SELECT 1 FROM user_credentials
				    WHERE user_id = ? AND is_moderator AND email_verified_at IS NOT NULL)
				""", Boolean.class, id);
		if (!Boolean.TRUE.equals(allowed)) throw new AccessDeniedException("Moderator access required");
	}

	record ReportPage(List<Report> items, boolean hasNext) {
	}

	record Report(UUID id, UUID conversationId, String title, String reason, String notes, OffsetDateTime createdAt) {
	}
}
