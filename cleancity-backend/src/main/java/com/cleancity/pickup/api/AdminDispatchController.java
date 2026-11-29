package com.cleancity.pickup.api;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminDispatchController {

	private final DispatchService dispatchService;

	public AdminDispatchController(DispatchService dispatchService) {
		this.dispatchService = dispatchService;
	}

	@GetMapping("/requests")
	public PickupDispatchPageResponse listRequests(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(required = false) Long wardId,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return dispatchService.listRequests(manager, status, date, wardId, page, size);
	}

	@GetMapping("/workers")
	public AdminWorkerPageResponse listWorkers(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@RequestParam(required = false) Long wardId,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return dispatchService.listWorkers(manager, wardId, page, size);
	}

	@PatchMapping("/requests/{id}/approve")
	public PickupDispatchResponse approve(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String id) {
		return dispatchService.approve(manager, id);
	}

	@PatchMapping("/requests/{id}/schedule")
	public PickupDispatchResponse schedule(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String id) {
		return dispatchService.schedule(manager, id);
	}

	@PatchMapping("/requests/{id}/assign")
	public PickupDispatchResponse assign(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String id,
			@Valid @RequestBody AssignPickupRequest request) {
		return dispatchService.assign(manager, id, request);
	}
}
