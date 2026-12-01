package com.forksy.backend.auth;

import java.util.Locale;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

	private final AccountRepository accountRepository;
	private final PasswordEncoder passwordEncoder;
	private final AccountEmailService accountEmails;

	AccountService(AccountRepository accountRepository, PasswordEncoder passwordEncoder, AccountEmailService accountEmails) {
		this.accountRepository = accountRepository;
		this.passwordEncoder = passwordEncoder;
		this.accountEmails = accountEmails;
	}

	@Transactional
	public AccountResponse register(RegisterRequest request) {
		String email = normalizeEmail(request.email());
		String displayName = request.displayName().trim();
		String passwordHash = passwordEncoder.encode(request.password());

		try {
			UUID userId = accountRepository.createAccount(email, displayName, passwordHash);
			accountEmails.queueRegistrationVerification(userId, email);
			return accountRepository.findAccount(userId)
					.orElseThrow(() -> new IllegalStateException("Created account could not be loaded"));
		} catch (DuplicateKeyException exception) {
			throw new EmailAlreadyRegisteredException();
		}
	}

	public AccountResponse getAccount(UUID id) {
		return accountRepository.findAccount(id)
				.orElseThrow(() -> new IllegalStateException("Authenticated account could not be loaded"));
	}

	boolean isSessionCurrent(AccountPrincipal principal) {
		return !accountEmails.enabled() || accountRepository.hasCurrentCredentials(principal.id(), principal.credentialVersion());
	}

	static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
