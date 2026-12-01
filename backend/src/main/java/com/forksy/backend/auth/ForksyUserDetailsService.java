package com.forksy.backend.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
class ForksyUserDetailsService implements UserDetailsService {

	private final AccountRepository accountRepository;

	ForksyUserDetailsService(AccountRepository accountRepository) {
		this.accountRepository = accountRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		return accountRepository.findPrincipalByEmail(AccountService.normalizeEmail(username))
				.orElseThrow(() -> new UsernameNotFoundException("Account was not found"));
	}
}
