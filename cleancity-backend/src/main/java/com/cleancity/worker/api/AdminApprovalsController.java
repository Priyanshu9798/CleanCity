package com.cleancity.worker.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@Validated
@RestController
@RequestMapping("/api/admin/approvals")
public class AdminApprovalsController {

	private final WorkerApplicationService applicationService;

	public AdminApprovalsController(WorkerApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@GetMapping
	public WorkerApplicationPageResponse list(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@RequestParam(required = false) String status,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return applicationService.listForReview(manager, status, page, size);
	}

	@PostMapping("/{id}/approve")
	public WorkerApplicationResponse approve(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String id,
			@Valid @RequestBody(required = false) ReviewWorkerApplicationRequest request) {
		return applicationService.approve(manager, id, request);
	}

	@PostMapping("/{id}/reject")
	public WorkerApplicationResponse reject(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String id,
			@Valid @RequestBody(required = false) ReviewWorkerApplicationRequest request) {
		return applicationService.reject(manager, id, request);
	}

	@PostMapping("/{id}/info")
	public WorkerApplicationResponse requestInformation(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String id,
			@Valid @RequestBody(required = false) ReviewWorkerApplicationRequest request) {
		return applicationService.requestInformation(manager, id, request);
	}
}
