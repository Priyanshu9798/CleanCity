package com.cleancity.worker.api;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@RestController
@RequestMapping("/api/worker/application")
public class WorkerApplicationController {

	private final WorkerApplicationService applicationService;

	public WorkerApplicationController(WorkerApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@GetMapping
	public WorkerApplicationResponse getMyApplication(
			@AuthenticationPrincipal CleanCityUserDetails user) {
		return applicationService.getMyApplication(user);
	}

	@PutMapping
	public WorkerApplicationResponse resubmit(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@Valid @RequestBody SubmitWorkerApplicationRequest request) {
		return applicationService.resubmit(user, request);
	}
}
