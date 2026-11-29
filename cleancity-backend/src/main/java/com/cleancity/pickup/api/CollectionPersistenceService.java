package com.cleancity.pickup.api;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupCollection;
import com.cleancity.pickup.model.PickupCollectionEvidence;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.model.PickupStatusEvent;
import com.cleancity.pickup.repository.PickupCollectionEvidenceRepository;
import com.cleancity.pickup.repository.PickupCollectionRepository;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.pickup.repository.PickupStatusEventRepository;
import com.cleancity.scheduling.repository.SlotCapacityRepository;
import com.cleancity.worker.api.WorkerShiftService;

@Service
public class CollectionPersistenceService {

	private final PickupRequestRepository pickupRepository;
	private final PickupStatusEventRepository eventRepository;
	private final PickupCollectionRepository collectionRepository;
	private final PickupCollectionEvidenceRepository evidenceRepository;
	private final WorkerShiftService workerShiftService;
	private final SlotCapacityRepository capacityRepository;

	public CollectionPersistenceService(
			PickupRequestRepository pickupRepository,
			PickupStatusEventRepository eventRepository,
			PickupCollectionRepository collectionRepository,
			PickupCollectionEvidenceRepository evidenceRepository,
			WorkerShiftService workerShiftService,
			SlotCapacityRepository capacityRepository) {
		this.pickupRepository = pickupRepository;
		this.eventRepository = eventRepository;
		this.collectionRepository = collectionRepository;
		this.evidenceRepository = evidenceRepository;
		this.workerShiftService = workerShiftService;
		this.capacityRepository = capacityRepository;
	}

	@Transactional
	public CollectionCompletionResponse complete(
			CleanCityUserDetails worker,
			String pickupId,
			CompleteCollectionRequest request,
			List<ValidatedCollectionPhoto> photos,
			List<String> objectKeys) {
		if (worker.getRole() != Role.WORKER || !worker.isActiveWorker()) {
			throw new ApiForbiddenException();
		}
		if (!workerShiftService.hasActiveShift(worker.getId())) {
			throw new ApiConflictException("WORKER_NOT_ON_SHIFT", "Start a shift before updating assigned tasks.");
		}
		PickupRequest pickup = pickupRepository.findForWorkerUpdate(pickupId, worker.getId())
				.orElseThrow(() -> new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found."));
		if (pickup.getStatus() != PickupStatus.ARRIVED) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Only an arrived pickup can be marked collected.");
		}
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

		if (photos.size() != objectKeys.size()) {
			throw new IllegalArgumentException("Collection evidence and uploaded object keys do not match.");
		}

		Instant collectedAt = Instant.now();
		PickupCollection collection = new PickupCollection(
				pickupId,
				worker.getId(),
				request.weightKg(),
				request.segregationStatus(),
				collectedAt);
		collectionRepository.saveAndFlush(collection);

		List<PickupCollectionEvidence> evidence = new java.util.ArrayList<>();
		for (int index = 0; index < photos.size(); index++) {
			ValidatedCollectionPhoto photo = photos.get(index);
			evidence.add(new PickupCollectionEvidence(
					pickupId,
					worker.getId(),
					photo.type(),
					objectKeys.get(index),
					photo.contentType(),
					photo.file().getSize(),
					photo.sha256()));
		}
		evidenceRepository.saveAllAndFlush(evidence);

		PickupStatus previousStatus = pickup.getStatus();
		pickup.markCollected();
		pickupRepository.saveAndFlush(pickup);
		eventRepository.saveAndFlush(PickupStatusEvent.collected(pickup, worker.getId(), previousStatus));
		return CollectionCompletionResponse.from(collection, evidence);
	}
}
