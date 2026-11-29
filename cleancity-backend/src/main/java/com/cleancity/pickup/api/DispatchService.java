package com.cleancity.pickup.api;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.model.PickupStatusEvent;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.pickup.repository.PickupStatusEventRepository;
import com.cleancity.scheduling.repository.SlotCapacityRepository;
import com.cleancity.worker.api.WorkerShiftService;

@Service
public class DispatchService {

	private static final ZoneId MUNICIPAL_TIME_ZONE = ZoneId.of("Asia/Kolkata");

	private final PickupRequestRepository pickupRepository;
	private final PickupStatusEventRepository eventRepository;
	private final UserAccountRepository userRepository;
	private final SlotCapacityRepository capacityRepository;
	private final WorkerShiftService workerShiftService;

	public DispatchService(
			PickupRequestRepository pickupRepository,
			PickupStatusEventRepository eventRepository,
			UserAccountRepository userRepository,
			SlotCapacityRepository capacityRepository,
			WorkerShiftService workerShiftService) {
		this.pickupRepository = pickupRepository;
		this.eventRepository = eventRepository;
		this.userRepository = userRepository;
		this.capacityRepository = capacityRepository;
		this.workerShiftService = workerShiftService;
	}

	@Transactional(readOnly = true)
	public PickupDispatchPageResponse listRequests(
			CleanCityUserDetails manager,
			String statusFilter,
			LocalDate date,
			Long requestedWardId,
			int page,
			int size) {
		ManagerScope scope = managerScope(manager, requestedWardId);
		PickupStatus status = parseStatus(statusFilter);
		Pageable pageable = PageRequest.of(
				page,
				size,
				Sort.by(Sort.Order.asc("collectionDate"), Sort.Order.asc("createdAt"), Sort.Order.asc("id")));
		return PickupDispatchPageResponse.from(pickupRepository.findForManager(
				scope.municipalityId(),
				scope.wardId(),
				date,
				status,
				pageable));
	}

	@Transactional(readOnly = true)
	public AdminWorkerPageResponse listWorkers(
			CleanCityUserDetails manager,
			Long requestedWardId,
			int page,
			int size) {
		ManagerScope scope = managerScope(manager, requestedWardId);
		Page<UserAccount> workers = userRepository.findActiveWorkers(
				Role.WORKER,
				AccountStatus.ACTIVE,
				scope.municipalityId(),
				scope.wardId(),
				PageRequest.of(page, size, Sort.by("displayName").ascending().and(Sort.by("id"))));
		return AdminWorkerPageResponse.from(workers);
	}

	@Transactional
	public PickupDispatchResponse approve(CleanCityUserDetails manager, String pickupId) {
		PickupRequest pickup = findForManagerUpdate(manager, pickupId);
		requireStatus(pickup, PickupStatus.PENDING, "Only pending pickups can be approved.");
		PickupStatus previousStatus = pickup.getStatus();
		pickup.approve();
		pickupRepository.saveAndFlush(pickup);
		recordEvent(pickup, manager.getId(), "APPROVED", previousStatus, null, null);
		return dispatchResponse(pickup.getId());
	}

	@Transactional
	public PickupDispatchResponse schedule(CleanCityUserDetails manager, String pickupId) {
		PickupRequest pickup = findForManagerUpdate(manager, pickupId);
		requireStatus(pickup, PickupStatus.APPROVED, "Only approved pickups can be scheduled.");
		PickupStatus previousStatus = pickup.getStatus();
		pickup.schedule();
		pickupRepository.saveAndFlush(pickup);
		recordEvent(pickup, manager.getId(), "SCHEDULED", previousStatus, null, null);
		return dispatchResponse(pickup.getId());
	}

	@Transactional
	public PickupDispatchResponse assign(
			CleanCityUserDetails manager,
			String pickupId,
			AssignPickupRequest request) {
		PickupRequest pickup = findForManagerUpdate(manager, pickupId);
		if (pickup.getStatus() != PickupStatus.SCHEDULED && pickup.getStatus() != PickupStatus.ASSIGNED) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Only scheduled or not-yet-started assigned pickups can be assigned.");
		}

		String workerId = request.workerId().trim();
		UserAccount worker = userRepository.findActiveWorkerForAssignment(
				workerId,
				Role.WORKER,
				AccountStatus.ACTIVE,
				pickup.getMunicipalityId(),
				pickup.getWardId())
				.orElseThrow(() -> new ApiFieldValidationException(
						"workerId",
						"Choose an active, verified worker assigned to this ward."));

		String previousWorkerId = pickup.getAssignedWorkerId();
		if (worker.getId().equals(previousWorkerId)) {
			return dispatchResponse(pickup.getId());
		}
		PickupStatus previousStatus = pickup.getStatus();
		pickup.assignTo(worker.getId());
		pickupRepository.saveAndFlush(pickup);
		recordEvent(
				pickup,
				manager.getId(),
				previousWorkerId == null ? "ASSIGNED" : "REASSIGNED",
				previousStatus,
				previousWorkerId,
				null);
		return dispatchResponse(pickup.getId());
	}

	@Transactional(readOnly = true)
	public WorkerTaskPageResponse listWorkerTasks(
			CleanCityUserDetails worker,
			LocalDate date,
			int page,
			int size) {
		requireActiveWorker(worker);
		LocalDate taskDate = date == null ? LocalDate.now(MUNICIPAL_TIME_ZONE) : date;
		Page<PickupDispatchProjection> tasks = pickupRepository.findTasksForWorker(
				worker.getId(),
				taskDate,
				java.util.List.of(PickupStatus.ASSIGNED, PickupStatus.ON_THE_WAY, PickupStatus.ARRIVED),
				PageRequest.of(page, size));
		return WorkerTaskPageResponse.from(tasks);
	}

	@Transactional
	public PickupResponse startRoute(CleanCityUserDetails worker, String pickupId) {
		return transitionWorkerTask(worker, pickupId, PickupStatus.ASSIGNED, "ON_THE_WAY", PickupStatus.ON_THE_WAY);
	}

	@Transactional
	public PickupResponse markArrived(CleanCityUserDetails worker, String pickupId) {
		return transitionWorkerTask(worker, pickupId, PickupStatus.ON_THE_WAY, "ARRIVED", PickupStatus.ARRIVED);
	}

	@Transactional
	public PickupResponse fail(
			CleanCityUserDetails worker,
			String pickupId,
			FailPickupRequest request) {
		requireActiveWorker(worker);
		requireWorkerOnShift(worker);
		PickupRequest pickup = pickupRepository.findForWorkerUpdate(pickupId, worker.getId())
				.orElseThrow(() -> pickupNotFound());
		if (pickup.getStatus() != PickupStatus.ASSIGNED
				&& pickup.getStatus() != PickupStatus.ON_THE_WAY
				&& pickup.getStatus() != PickupStatus.ARRIVED) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Only an active assigned pickup can be marked failed.");
		}

		String reason = request.reason().trim();
		int released = capacityRepository.releaseIfReserved(
				pickup.getMunicipalityId(),
				pickup.getWardId(),
				pickup.getCollectionDate(),
				pickup.getSlot().name());
		if (released != 1) {
			throw new ApiConflictException(
					"CAPACITY_RESERVATION_MISMATCH",
					"Pickup capacity could not be released; contact an administrator.");
		}
		PickupStatus previousStatus = pickup.getStatus();
		pickup.fail();
		pickupRepository.saveAndFlush(pickup);
		recordEvent(pickup, worker.getId(), "FAILED", previousStatus, pickup.getAssignedWorkerId(), reason);
		return responseWithHistory(pickup);
	}

	private PickupResponse transitionWorkerTask(
			CleanCityUserDetails worker,
			String pickupId,
			PickupStatus expectedStatus,
			String eventType,
			PickupStatus nextStatus) {
		requireActiveWorker(worker);
		requireWorkerOnShift(worker);
		PickupRequest pickup = pickupRepository.findForWorkerUpdate(pickupId, worker.getId())
				.orElseThrow(() -> pickupNotFound());
		requireStatus(pickup, expectedStatus, "This pickup cannot be moved to the requested status.");
		switch (nextStatus) {
			case ON_THE_WAY -> pickup.startRoute();
			case ARRIVED -> pickup.markArrived();
			default -> throw new IllegalStateException("Unsupported worker transition.");
		}
		pickupRepository.saveAndFlush(pickup);
		recordEvent(pickup, worker.getId(), eventType, expectedStatus, pickup.getAssignedWorkerId(), null);
		return responseWithHistory(pickup);
	}

	private PickupRequest findForManagerUpdate(CleanCityUserDetails manager, String pickupId) {
		ManagerScope scope = managerScope(manager, null);
		return pickupRepository.findForManagerUpdate(pickupId, scope.municipalityId(), scope.wardId())
				.orElseThrow(() -> pickupNotFound());
	}

	private ManagerScope managerScope(CleanCityUserDetails manager, Long requestedWardId) {
		return switch (manager.getRole()) {
			case SUPER_ADMIN -> new ManagerScope(null, requestedWardId);
			case CITY_ADMIN -> {
				if (manager.getMunicipalityId() == null) {
					throw new ApiForbiddenException();
				}
				yield new ManagerScope(manager.getMunicipalityId(), requestedWardId);
			}
			case WARD_OFFICER -> {
				if (manager.getMunicipalityId() == null || manager.getWardId() == null
						|| (requestedWardId != null && !requestedWardId.equals(manager.getWardId()))) {
					throw new ApiForbiddenException();
				}
				yield new ManagerScope(manager.getMunicipalityId(), manager.getWardId());
			}
			default -> throw new ApiForbiddenException();
		};
	}

	private void requireActiveWorker(CleanCityUserDetails worker) {
		if (worker.getRole() != Role.WORKER || !worker.isActiveWorker()) {
			throw new ApiForbiddenException();
		}
	}

	private void requireWorkerOnShift(CleanCityUserDetails worker) {
		if (!workerShiftService.hasActiveShift(worker.getId())) {
			throw new ApiConflictException("WORKER_NOT_ON_SHIFT", "Start a shift before updating assigned tasks.");
		}
	}

	private void requireStatus(PickupRequest pickup, PickupStatus expected, String message) {
		if (pickup.getStatus() != expected) {
			throw new ApiConflictException("PICKUP_STATE_CONFLICT", message);
		}
	}

	private PickupStatus parseStatus(String value) {
		if (value == null || value.isBlank() || value.trim().equalsIgnoreCase("ALL")) {
			return null;
		}
		try {
			return PickupStatus.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ApiFieldValidationException("status", "Choose a valid pickup status.");
		}
	}

	private PickupDispatchResponse dispatchResponse(String pickupId) {
		PickupDispatchProjection projection = pickupRepository.findDispatchProjectionById(pickupId)
				.orElseThrow(() -> pickupNotFound());
		return PickupDispatchResponse.from(projection);
	}

	private PickupResponse responseWithHistory(PickupRequest pickup) {
		return PickupResponse.from(
				pickup,
				eventRepository.findAllByPickupRequestIdOrderByCreatedAtAscIdAsc(pickup.getId()));
	}

	private void recordEvent(
			PickupRequest pickup,
			String actorUserId,
			String eventType,
			PickupStatus previousStatus,
			String previousWorkerId,
			String reason) {
		eventRepository.saveAndFlush(PickupStatusEvent.transition(
				pickup,
				actorUserId,
				eventType,
				previousStatus,
				previousWorkerId,
				reason));
	}

	private ApiNotFoundException pickupNotFound() {
		return new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found.");
	}

	private record ManagerScope(Long municipalityId, Long wardId) {
	}
}
