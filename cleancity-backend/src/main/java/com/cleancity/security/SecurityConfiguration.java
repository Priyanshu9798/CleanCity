package com.cleancity.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.cleancity.identity.security.CleanCityUserDetails;

@Configuration
public class SecurityConfiguration {

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy() {
		return new ChangeSessionIdAuthenticationStrategy();
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			SecurityContextRepository securityContextRepository) throws Exception {
		HttpSessionCsrfTokenRepository csrfTokenRepository = new HttpSessionCsrfTokenRepository();

		http
				.cors(Customizer.withDefaults())
				.csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
				.securityContext(context -> context.securityContextRepository(securityContextRepository))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.GET, "/api/health", "/api/auth/csrf", "/actuator/health")
						.permitAll()
						.requestMatchers(HttpMethod.GET, "/api/public/municipalities", "/api/public/municipalities/**")
						.permitAll()
						.requestMatchers("/api/addresses", "/api/addresses/**")
						.hasRole("CITIZEN")
						.requestMatchers(HttpMethod.GET, "/api/slots/availability")
						.hasRole("CITIZEN")
						.requestMatchers("/api/admin/slot-capacity", "/api/admin/slot-capacity/**")
						.hasAnyRole("CITY_ADMIN", "WARD_OFFICER", "SUPER_ADMIN")
						.requestMatchers("/api/admin/approvals", "/api/admin/approvals/**")
						.hasAnyRole("CITY_ADMIN", "WARD_OFFICER", "SUPER_ADMIN")
						.requestMatchers("/api/admin/requests", "/api/admin/requests/**",
								"/api/admin/workers", "/api/admin/workers/**")
						.hasAnyRole("CITY_ADMIN", "WARD_OFFICER", "SUPER_ADMIN")
						.requestMatchers("/api/admin/admin-users", "/api/admin/admin-users/**")
						.hasAnyRole("CITY_ADMIN", "SUPER_ADMIN")
						.requestMatchers("/api/worker/application", "/api/worker/application/**")
						.hasRole("WORKER")
						.requestMatchers("/api/worker/**")
						.access((authentication, context) -> {
							var currentAuthentication = authentication.get();
							Object principal = currentAuthentication.getPrincipal();
							return new AuthorizationDecision(currentAuthentication.isAuthenticated()
									&& principal instanceof CleanCityUserDetails user
									&& user.isActiveWorker());
						})
						.requestMatchers("/api/pickup-requests", "/api/pickup-requests/**")
						.hasRole("CITIZEN")
						.requestMatchers("/api/complaints", "/api/complaints/**")
						.hasRole("CITIZEN")
						.requestMatchers(HttpMethod.POST, "/api/auth/login")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/register")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/register-worker")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/accept-admin-invitation")
						.permitAll()
						.requestMatchers(HttpMethod.GET, "/api/auth/accept-admin-invitation")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/resend-verification")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/forgot-password", "/api/auth/reset-password")
						.permitAll()
						.requestMatchers(HttpMethod.GET, "/api/auth/verify-email")
						.permitAll()
						.anyRequest().authenticated())
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.sessionManagement(session -> session.sessionFixation(fixation -> fixation.changeSessionId()))
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable);
		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${cleancity.frontend-origin:http://localhost:5173}") String frontendOrigin) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(Arrays.stream(frontendOrigin.split(","))
				.map(String::trim)
				.filter(origin -> !origin.isEmpty())
				.toList());
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of(
				HttpHeaders.ACCEPT,
				HttpHeaders.CONTENT_TYPE,
				"X-CSRF-TOKEN",
				"X-Requested-With"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}
}
