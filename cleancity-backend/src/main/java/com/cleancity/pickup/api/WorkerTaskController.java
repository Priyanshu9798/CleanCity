package com.cleancity.pickup.api;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@Validated
@RestController
@RequestMapping("/api/worker/tasks")
public class WorkerTaskController {

	private final DispatchService dispatchService;
	private final CollectionVerificationService verificationService;
	private final CollectionCompletionService collectionCompletionService;

	public WorkerTaskController(
			DispatchService dispatchService,
			CollectionVerificationService verificationService,
			CollectionCompletionService collectionCompletionService) {
		this.dispatchService = dispatchService;
		this.verificationService = verificationService;
		this.collectionCompletionService = collectionCompletionService;
	}

	@GetMapping
	public WorkerTaskPageResponse listTasks(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@RequestParam(required = false) LocalDate date,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return dispatchService.listWorkerTasks(worker, date, page, size);
	}

	@PatchMapping("/{id}/on-the-way")
	public PickupResponse startRoute(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@PathVariable String id) {
		return dispatchService.startRoute(worker, id);
	}

	@PatchMapping("/{id}/arrived")
	public PickupResponse markArrived(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@PathVariable String id) {
		return dispatchService.markArrived(worker, id);
	}

	@PatchMapping("/{id}/fail")
	public PickupResponse fail(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@PathVariable String id,
			@Valid @RequestBody FailPickupRequest request) {
		return dispatchService.fail(worker, id, request);
	}

	@PostMapping("/{id}/collection-code")
	public CollectionCodeResponse sendCollectionCode(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@PathVariable String id) {
		return verificationService.issueCode(worker, id);
	}

	@PostMapping(value = "/{id}/collection", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public CollectionCompletionResponse completeCollection(
			@AuthenticationPrincipal CleanCityUserDetails worker,
			@PathVariable String id,
			@Valid @RequestPart("details") CompleteCollectionRequest request,
			@RequestPart("before") java.util.List<MultipartFile> before,
			@RequestPart("after") java.util.List<MultipartFile> after) {
		return collectionCompletionService.complete(worker, id, request, before, after);
	}
}
