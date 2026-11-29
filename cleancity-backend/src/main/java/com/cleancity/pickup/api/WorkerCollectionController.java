package com.cleancity.pickup.api;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@Validated
@RestController
@RequestMapping("/api/worker/collections")
public class WorkerCollectionController {

	private final WorkerCollectionService workerCollectionService;

	public WorkerCollectionController(WorkerCollectionService workerCollectionService) {
		this.workerCollectionService = workerCollectionService;
	}

	@GetMapping
	public WorkerCollectionPageResponse list(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return workerCollectionService.list(worker, date, page, size);
	}
}
