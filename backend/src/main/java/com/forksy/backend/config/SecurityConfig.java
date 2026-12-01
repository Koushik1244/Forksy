package com.forksy.backend.config;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import com.forksy.backend.auth.AccountService;
import com.forksy.backend.auth.AccountSessionFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.CompositeLogoutHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfLogoutHandler;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			CsrfTokenRepository csrfTokenRepository,
			SecurityContextRepository securityContextRepository,
			AccountService accountService,
			LogoutHandler logoutHandler,
			ObjectMapper objectMapper) throws Exception {
		return http
				.csrf(csrf -> csrf
						.csrfTokenRepository(csrfTokenRepository)
						.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
				.cors(Customizer.withDefaults())
				.securityContext(securityContext -> securityContext
						.securityContextRepository(securityContextRepository))
				.addFilterAfter(new AccountSessionFilter(accountService, logoutHandler), SecurityContextHolderFilter.class)
				.sessionManagement(session -> session
						.sessionAuthenticationStrategy(new ChangeSessionIdAuthenticationStrategy()))
				.exceptionHandling(exceptionHandling -> exceptionHandling
						.authenticationEntryPoint((request, response, exception) -> writeProblem(
								objectMapper,
								response,
								HttpStatus.UNAUTHORIZED,
								"Authentication required",
								"Authentication is required to access this resource."))
						.accessDeniedHandler((request, response, exception) -> writeProblem(
								objectMapper,
								response,
								HttpStatus.FORBIDDEN,
								"Access denied",
								"The request is not permitted.")))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/actuator/prometheus").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf", "/api/v1/auth/email-options").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
								"/api/v1/auth/verify-email", "/api/v1/auth/verify-email/request",
								"/api/v1/auth/password-reset", "/api/v1/auth/password-reset/request").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/conversations/mine").authenticated()
						.requestMatchers(HttpMethod.GET, "/api/v1/conversations",
								"/api/v1/conversations/**").permitAll()
						.anyRequest().authenticated())
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.build();
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository(@Value("${FORKSY_SECURE_COOKIES:false}") boolean secureCookies) {
		CookieCsrfTokenRepository repository = new CookieCsrfTokenRepository();
		repository.setCookiePath("/");
		repository.setCookieCustomizer(cookie -> {
			cookie.sameSite("Lax");
			if (secureCookies) cookie.secure(true);
		});
		return repository;
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy(CsrfTokenRepository csrfTokenRepository) {
		return new CompositeSessionAuthenticationStrategy(List.of(
				new ChangeSessionIdAuthenticationStrategy(),
				new CsrfAuthenticationStrategy(csrfTokenRepository)));
	}

	@Bean
	LogoutHandler logoutHandler(
			CsrfTokenRepository csrfTokenRepository,
			SecurityContextRepository securityContextRepository) {
		SecurityContextLogoutHandler securityContextLogoutHandler = new SecurityContextLogoutHandler();
		securityContextLogoutHandler.setSecurityContextRepository(securityContextRepository);
		return new CompositeLogoutHandler(
				securityContextLogoutHandler,
				new CsrfLogoutHandler(csrfTokenRepository));
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new DelegatingPasswordEncoder(
				"pbkdf2",
				Map.of("pbkdf2", Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()));
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${forksy.frontend-origin:http://localhost:3000}") String frontendOrigin) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(List.of(frontendOrigin));
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
		configuration.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	private static void writeProblem(
			ObjectMapper objectMapper,
			HttpServletResponse response,
			HttpStatus status,
			String title,
			String detail) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		objectMapper.writeValue(response.getOutputStream(), problem);
	}
}
