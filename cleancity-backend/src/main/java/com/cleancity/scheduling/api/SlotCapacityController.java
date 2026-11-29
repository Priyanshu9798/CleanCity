package com.cleancity.scheduling.api;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@RestController
public class SlotCapacityController {

	private final SlotCapacityService capacityService;

	public SlotCapacityController(SlotCapacityService capacityService) {
		this.capacityService = capacityService;
	}

	@GetMapping("/api/slots/availability")
	public List<SlotAvailabilityResponse> citizenAvailability(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@RequestParam Long wardId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return capacityService.citizenAvailability(user, wardId, date);
	}

	@GetMapping("/api/admin/slot-capacity")
	public List<SlotAvailabilityResponse> managerAvailability(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@RequestParam Long wardId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return capacityService.managerAvailability(user, wardId, date);
	}

	@PutMapping("/api/admin/slot-capacity")
	public SlotCapacityResponse configure(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@Valid @RequestBody SlotCapacityRequest request) {
		return capacityService.configure(user, request);
	}
}
