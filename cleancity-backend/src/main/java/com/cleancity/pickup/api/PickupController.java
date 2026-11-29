package com.cleancity.pickup.api;

import java.net.URI;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.cleancity.identity.security.CleanCityUserDetails;

@Validated
@RestController
@RequestMapping("/api/pickup-requests")
public class PickupController {

	private final PickupService pickupService;

	public PickupController(PickupService pickupService) {
		this.pickupService = pickupService;
	}

	@PostMapping
	public ResponseEntity<PickupResponse> create(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
			@Valid @RequestBody CreatePickupRequest request) {
		PickupResponse response = pickupService.create(user, request, idempotencyKey);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@GetMapping
	public PickupPageResponse list(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@RequestParam(required = false) String status,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return pickupService.list(user, status, page, size);
	}

	@GetMapping("/{id}")
	public PickupResponse get(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@PathVariable String id) {
		return pickupService.get(user, id);
	}

	@PatchMapping("/{id}/cancel")
	public PickupResponse cancel(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@PathVariable String id) {
		return pickupService.cancel(user, id);
	}

	@PatchMapping("/{id}/reschedule")
	public PickupResponse reschedule(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@PathVariable String id,
			@Valid @RequestBody ReschedulePickupRequest request) {
		return pickupService.reschedule(user, id, request);
	}
}
