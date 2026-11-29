package com.cleancity.pickup.api;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.CollectionEvidenceType;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.worker.api.WorkerShiftService;

@Service
public class CollectionCompletionService {

	private static final Logger LOGGER = LoggerFactory.getLogger(CollectionCompletionService.class);

	private final PickupRequestRepository pickupRepository;
	private final WorkerShiftService workerShiftService;
	private final CollectionVerificationService verificationService;
	private final CollectionPhotoValidator photoValidator;
	private final CollectionEvidenceStorage evidenceStorage;
	private final CollectionPersistenceService persistenceService;

	public CollectionCompletionService(
			PickupRequestRepository pickupRepository,
			WorkerShiftService workerShiftService,
			CollectionVerificationService verificationService,
			CollectionPhotoValidator photoValidator,
			CollectionEvidenceStorage evidenceStorage,
			CollectionPersistenceService persistenceService) {
		this.pickupRepository = pickupRepository;
		this.workerShiftService = workerShiftService;
		this.verificationService = verificationService;
		this.photoValidator = photoValidator;
		this.evidenceStorage = evidenceStorage;
		this.persistenceService = persistenceService;
	}

	public CollectionCompletionResponse complete(
			CleanCityUserDetails worker,
			String pickupId,
			CompleteCollectionRequest request,
			List<MultipartFile> beforeFiles,
			List<MultipartFile> afterFiles) {
		requireWorkerAndShift(worker);
		PickupRequest pickup = pickupRepository.findByIdAndAssignedWorkerId(pickupId, worker.getId())
				.orElseThrow(() -> new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found."));
		if (pickup.getStatus() != PickupStatus.ARRIVED) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Only an arrived pickup can be marked collected.");
		}

		List<ValidatedCollectionPhoto> photos = validatePhotos(beforeFiles, afterFiles);
		verificationService.verifyCode(pickupId, request.code());

		List<String> objectKeys = new ArrayList<>();
		CollectionCompletionResponse response;
		try {
			for (ValidatedCollectionPhoto photo : photos) {
				String objectKey = objectKey(pickupId, photo);
				objectKeys.add(objectKey);
				evidenceStorage.store(objectKey, photo);
			}
			response = persistenceService.complete(worker, pickupId, request, photos, objectKeys);
		} catch (RuntimeException exception) {
			cleanupStoredObjects(objectKeys, exception);
			throw exception;
		}
		try {
			verificationService.consumeCode(pickupId);
		} catch (DataAccessException cleanupFailure) {
			LOGGER.warn(
					"Collection completed but its Redis verification code remains until expiry for pickup {}",
					pickupId,
					cleanupFailure);
		}
		return response;
	}

	private List<ValidatedCollectionPhoto> validatePhotos(
			List<MultipartFile> beforeFiles,
			List<MultipartFile> afterFiles) {
		validateCount(beforeFiles, CollectionEvidenceType.BEFORE);
		validateCount(afterFiles, CollectionEvidenceType.AFTER);
		List<ValidatedCollectionPhoto> photos = new ArrayList<>(beforeFiles.size() + afterFiles.size());
		beforeFiles.forEach(file -> photos.add(photoValidator.validate(file, CollectionEvidenceType.BEFORE)));
		afterFiles.forEach(file -> photos.add(photoValidator.validate(file, CollectionEvidenceType.AFTER)));
		return photos;
	}

	private void validateCount(List<MultipartFile> files, CollectionEvidenceType type) {
		if (files == null || files.isEmpty() || files.size() > CollectionPhotoValidator.MAX_PHOTOS_PER_TYPE) {
			throw new com.cleancity.common.api.ApiFieldValidationException(
					type.name().toLowerCase(),
					"Provide between one and five " + type.name().toLowerCase() + " images.");
		}
	}

	private String objectKey(String pickupId, ValidatedCollectionPhoto photo) {
		String extension = switch (photo.contentType()) {
			case "image/jpeg" -> "jpg";
			case "image/png" -> "png";
			case "image/webp" -> "webp";
			default -> throw new IllegalArgumentException("Unsupported evidence content type.");
		};
		return "collections/" + pickupId + "/" + photo.type().name().toLowerCase()
				+ "/" + UUID.randomUUID() + "." + extension;
	}

	private void cleanupStoredObjects(List<String> objectKeys, RuntimeException originalFailure) {
		for (String objectKey : objectKeys) {
			try {
				evidenceStorage.delete(objectKey);
			} catch (EvidenceStorageException cleanupFailure) {
				originalFailure.addSuppressed(cleanupFailure);
				LOGGER.error("Could not remove unreferenced collection evidence object {}", objectKey, cleanupFailure);
			}
		}
	}

	private void requireWorkerAndShift(CleanCityUserDetails worker) {
		if (worker.getRole() != Role.WORKER || !worker.isActiveWorker()) {
			throw new ApiForbiddenException();
		}
		if (!workerShiftService.hasActiveShift(worker.getId())) {
			throw new ApiConflictException("WORKER_NOT_ON_SHIFT", "Start a shift before updating assigned tasks.");
		}
	}
}
