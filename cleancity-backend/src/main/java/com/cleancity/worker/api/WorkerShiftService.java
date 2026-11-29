package com.cleancity.worker.api;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.worker.model.WorkerShift;
import com.cleancity.worker.repository.WorkerShiftRepository;

@Service
public class WorkerShiftService {

	private static final List<PickupStatus> OPEN_TASK_STATUSES = List.of(
			PickupStatus.ASSIGNED,
			PickupStatus.ON_THE_WAY,
			PickupStatus.ARRIVED);

	private final WorkerShiftRepository shiftRepository;
	private final PickupRequestRepository pickupRepository;

	public WorkerShiftService(
			WorkerShiftRepository shiftRepository,
			PickupRequestRepository pickupRepository) {
		this.shiftRepository = shiftRepository;
		this.pickupRepository = pickupRepository;
	}

	@Transactional(readOnly = true)
	public WorkerShiftResponse current(CleanCityUserDetails worker) {
		requireActiveWorker(worker);
		WorkerShift shift = shiftRepository
				.findFirstByWorkerIdAndEndedAtIsNullOrderByStartedAtDesc(worker.getId())
				.orElse(null);
		return WorkerShiftResponse.from(shift, openTaskCount(worker.getId()));
	}

	@Transactional
	public WorkerShiftResponse start(CleanCityUserDetails worker) {
		requireActiveWorker(worker);
		if (shiftRepository.existsByWorkerIdAndEndedAtIsNull(worker.getId())) {
			throw new ApiConflictException("WORKER_SHIFT_ALREADY_ACTIVE", "A worker shift is already active.");
		}

		WorkerShift shift = new WorkerShift(
				worker.getId(),
				worker.getMunicipalityId(),
				worker.getWardId(),
				Instant.now());
		try {
			shiftRepository.saveAndFlush(shift);
		} catch (DataIntegrityViolationException exception) {
			throw new ApiConflictException("WORKER_SHIFT_ALREADY_ACTIVE", "A worker shift is already active.");
		}
		return WorkerShiftResponse.from(shift, openTaskCount(worker.getId()));
	}

	@Transactional
	public WorkerShiftResponse end(CleanCityUserDetails worker) {
		requireActiveWorker(worker);
		WorkerShift shift = shiftRepository.findActiveForUpdate(worker.getId())
				.orElseThrow(() -> new ApiConflictException(
						"WORKER_SHIFT_NOT_ACTIVE",
						"Start a shift before ending it."));
		long openTasks = openTaskCount(worker.getId());
		if (openTasks > 0) {
			throw new ApiConflictException(
					"WORKER_HAS_OPEN_TASKS",
					"Complete, report, or have an administrator reassign all open tasks before ending the shift.");
		}

		shift.end(Instant.now());
		shiftRepository.saveAndFlush(shift);
		return WorkerShiftResponse.from(shift, 0);
	}

	@Transactional(readOnly = true)
	public boolean hasActiveShift(String workerId) {
		return shiftRepository.existsByWorkerIdAndEndedAtIsNull(workerId);
	}

	private long openTaskCount(String workerId) {
		return pickupRepository.countByAssignedWorkerIdAndStatusIn(workerId, OPEN_TASK_STATUSES);
	}

	private void requireActiveWorker(CleanCityUserDetails worker) {
		if (worker.getRole() != Role.WORKER || !worker.isActiveWorker()) {
			throw new ApiForbiddenException();
		}
	}
}
