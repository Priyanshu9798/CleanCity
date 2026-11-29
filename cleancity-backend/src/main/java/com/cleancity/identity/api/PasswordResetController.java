package com.cleancity.identity.api;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class PasswordResetController {
	private final PasswordResetService passwordResetService;

	public PasswordResetController(PasswordResetService passwordResetService) {
		this.passwordResetService = passwordResetService;
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<RegistrationAcceptedResponse> forgot(
			@Valid @RequestBody ForgotPasswordRequest request) {
		return ResponseEntity.accepted().body(passwordResetService.forgot(request));
	}

	@PostMapping("/reset-password")
	public ResponseEntity<Void> reset(@Valid @RequestBody ResetPasswordRequest request) {
		passwordResetService.reset(request);
		return ResponseEntity.noContent().build();
	}
}
