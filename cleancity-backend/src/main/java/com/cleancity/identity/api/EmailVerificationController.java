package com.cleancity.identity.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/auth")
public class EmailVerificationController {

	private final EmailVerificationService emailVerificationService;

	public EmailVerificationController(EmailVerificationService emailVerificationService) {
		this.emailVerificationService = emailVerificationService;
	}

	@PostMapping("/resend-verification")
	public ResponseEntity<RegistrationAcceptedResponse> resendVerification(
			@Valid @RequestBody ResendVerificationRequest request) {
		return ResponseEntity.accepted().body(emailVerificationService.resend(request.email()));
	}

	@GetMapping("/verify-email")
	public VerificationResponse verifyEmail(
			@RequestParam @NotBlank @Size(max = 128) String token) {
		emailVerificationService.verify(token);
		return new VerificationResponse("Email verified. You can now sign in.");
	}

	public record VerificationResponse(String message) {
	}
}
