package com.cleancity.identity.api;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {

	private final RegistrationService registrationService;

	public RegistrationController(RegistrationService registrationService) {
		this.registrationService = registrationService;
	}

	@PostMapping("/register")
	public ResponseEntity<RegistrationAcceptedResponse> register(
			@Valid @RequestBody RegisterCitizenRequest request) {
		return ResponseEntity.accepted().body(registrationService.registerCitizen(request));
	}

	@PostMapping("/register-worker")
	public ResponseEntity<RegistrationAcceptedResponse> registerWorker(
			@Valid @RequestBody RegisterWorkerRequest request) {
		return ResponseEntity.accepted().body(registrationService.registerWorker(request));
	}
}
