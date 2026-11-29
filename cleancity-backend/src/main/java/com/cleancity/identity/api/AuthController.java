package com.cleancity.identity.api;

import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.common.api.ApiError;
import com.cleancity.identity.security.CleanCityUserDetails;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
	private final SecurityContextHolderStrategy securityContextHolderStrategy =
			SecurityContextHolder.getContextHolderStrategy();

	public AuthController(
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(
							request.email().trim(),
							request.password()));
		} catch (BadCredentialsException | DisabledException | LockedException exception) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiError(
							"INVALID_CREDENTIALS",
							"Invalid email or password, or the account is not active.",
							java.util.Map.of(),
							UUID.randomUUID().toString()));
		}

		if (!(authentication.getPrincipal() instanceof CleanCityUserDetails user)) {
			throw new AuthenticationServiceException("Authentication returned an unsupported principal.");
		}

		sessionAuthenticationStrategy.onAuthentication(authentication, servletRequest, servletResponse);
		if (authentication instanceof AbstractAuthenticationToken authenticatedToken) {
			authenticatedToken.eraseCredentials();
		} else {
			user.eraseCredentials();
		}
		SecurityContext context = securityContextHolderStrategy.createEmptyContext();
		context.setAuthentication(authentication);
		securityContextHolderStrategy.setContext(context);
		securityContextRepository.saveContext(context, servletRequest, servletResponse);

		return ResponseEntity.ok(SessionUserResponse.from(user));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse,
			Authentication authentication) {
		new SecurityContextLogoutHandler().logout(servletRequest, servletResponse, authentication);
		return ResponseEntity.noContent().build();
	}
}
