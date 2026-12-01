package com.forksy.backend.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

	private final AccountService accountService;
	private final AuthRateLimiter rateLimiter;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
	private final LogoutHandler logoutHandler;

	AuthController(
			AccountService accountService,
			AuthRateLimiter rateLimiter,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy,
			LogoutHandler logoutHandler) {
		this.accountService = accountService;
		this.rateLimiter = rateLimiter;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
		this.logoutHandler = logoutHandler;
	}

	@GetMapping("/csrf")
	CsrfResponse csrf(CsrfToken csrfToken) {
		return new CsrfResponse(csrfToken.getToken(), csrfToken.getHeaderName());
	}

	@PostMapping("/register")
	ResponseEntity<AccountResponse> register(
			@Valid @RequestBody RegisterRequest request,
			HttpServletRequest httpRequest) {
		rateLimiter.check(AuthRateLimiter.Operation.REGISTER, httpRequest.getRemoteAddr(), request.email());
		return ResponseEntity.status(HttpStatus.CREATED).body(accountService.register(request));
	}

	@PostMapping("/login")
	AccountResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse) {
		rateLimiter.check(AuthRateLimiter.Operation.LOGIN, httpRequest.getRemoteAddr(), request.email());
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
		sessionAuthenticationStrategy.onAuthentication(authentication, httpRequest, httpResponse);

		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);
		return accountService.getAccount(((AccountPrincipal) authentication.getPrincipal()).id());
	}

	@GetMapping("/me")
	AccountResponse currentAccount() {
		AccountPrincipal principal = (AccountPrincipal) SecurityContextHolder.getContext()
				.getAuthentication()
				.getPrincipal();
		return accountService.getAccount(principal.id());
	}

	@PostMapping("/logout")
	ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
		logoutHandler.logout(request, response, SecurityContextHolder.getContext().getAuthentication());
		return ResponseEntity.noContent().build();
	}
}
