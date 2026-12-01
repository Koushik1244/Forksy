package com.forksy.backend.auth;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
class AccountRepository {

	private static final RowMapper<AccountResponse> ACCOUNT_ROW_MAPPER = AccountRepository::mapAccount;
	private static final RowMapper<AccountPrincipal> PRINCIPAL_ROW_MAPPER = AccountRepository::mapPrincipal;

	private final JdbcTemplate jdbcTemplate;

	AccountRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	UUID createAccount(String email, String displayName, String passwordHash) {
		UUID userId = jdbcTemplate.queryForObject(
				"INSERT INTO users (display_name) VALUES (?) RETURNING id",
				UUID.class,
				displayName);
		jdbcTemplate.update(
				"INSERT INTO user_credentials (user_id, email, password_hash) VALUES (?, ?, ?)",
				userId,
				email,
				passwordHash);
		return userId;
	}

	Optional<AccountResponse> findAccount(UUID id) {
		List<AccountResponse> results = jdbcTemplate.query(
				"""
			SELECT u.id, c.email, u.display_name, u.created_at,
			       c.is_moderator AND c.email_verified_at IS NOT NULL AS moderator
				FROM users u
				JOIN user_credentials c ON c.user_id = u.id
				WHERE u.id = ?
				""",
				ACCOUNT_ROW_MAPPER,
				id);
		return results.stream().findFirst();
	}

	Optional<AccountPrincipal> findPrincipalByEmail(String email) {
		List<AccountPrincipal> results = jdbcTemplate.query(
				"""
				SELECT u.id, c.email, u.display_name, c.password_hash,
				       c.email_verified_at IS NOT NULL AS email_verified, c.credential_version
				FROM users u
				JOIN user_credentials c ON c.user_id = u.id
				WHERE c.email = ?
				""",
				PRINCIPAL_ROW_MAPPER,
				email);
		return results.stream().findFirst();
	}

	boolean hasCurrentCredentials(UUID id, int version) {
		return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
				"SELECT EXISTS (SELECT 1 FROM user_credentials WHERE user_id = ? AND credential_version = ?)",
				Boolean.class, id, version));
	}

	private static AccountResponse mapAccount(ResultSet resultSet, int rowNumber) throws SQLException {
		return new AccountResponse(
				resultSet.getObject("id", UUID.class),
				resultSet.getString("email"),
				resultSet.getString("display_name"),
				resultSet.getObject("created_at", OffsetDateTime.class),
				resultSet.getBoolean("moderator"));
	}

	private static AccountPrincipal mapPrincipal(ResultSet resultSet, int rowNumber) throws SQLException {
		return new AccountPrincipal(
				resultSet.getObject("id", UUID.class),
				resultSet.getString("email"),
				resultSet.getString("display_name"),
				resultSet.getString("password_hash"),
				resultSet.getBoolean("email_verified"),
				resultSet.getInt("credential_version"));
	}
}
