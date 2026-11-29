package com.cleancity.worker.api;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

@RestController
@RequestMapping("/api/worker/shift")
public class WorkerShiftController {

	private final WorkerShiftService workerShiftService;

	public WorkerShiftController(WorkerShiftService workerShiftService) {
		this.workerShiftService = workerShiftService;
	}

	@GetMapping
	public WorkerShiftResponse current(@AuthenticationPrincipal CleanCityUserDetails worker) {
		return workerShiftService.current(worker);
	}

	@PostMapping("/start")
	public WorkerShiftResponse start(@AuthenticationPrincipal CleanCityUserDetails worker) {
		return workerShiftService.start(worker);
	}

	@PostMapping("/end")
	public WorkerShiftResponse end(@AuthenticationPrincipal CleanCityUserDetails worker) {
		return workerShiftService.end(worker);
	}
}
