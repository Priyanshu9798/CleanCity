package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.CollectionSegregation;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.worker.api.WorkerShiftService;

class CollectionCompletionServiceTests {

	private final PickupRequestRepository pickupRepository = mock(PickupRequestRepository.class);
	private final WorkerShiftService workerShiftService = mock(WorkerShiftService.class);
	private final CollectionVerificationService verificationService = mock(CollectionVerificationService.class);
	private final CollectionEvidenceStorage evidenceStorage = mock(CollectionEvidenceStorage.class);
	private final CollectionPersistenceService persistenceService = mock(CollectionPersistenceService.class);
	private final CollectionCompletionService service = new CollectionCompletionService(
			pickupRepository,
			workerShiftService,
			verificationService,
			new CollectionPhotoValidator(),
			evidenceStorage,
			persistenceService);

	@Test
	void requiresBothEvidenceCategoriesAndPersistsOnlyValidatedPhotos() {
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findByIdAndAssignedWorkerId("pickup-1", "worker-1"))
				.thenReturn(Optional.of(arrivedPickup()));
		when(persistenceService.complete(
				any(CleanCityUserDetails.class),
				eq("pickup-1"),
				any(),
				any(),
				any()))
				.thenReturn(new CollectionCompletionResponse(
						"pickup-1", "COLLECTED", new BigDecimal("2.50"), "CORRECT", java.time.Instant.now(), List.of()));

		CollectionCompletionResponse response = service.complete(
				worker(),
				"pickup-1",
				new CompleteCollectionRequest("123456", new BigDecimal("2.50"), CollectionSegregation.CORRECT),
				List.of(png("before")),
				List.of(png("after")));

		assertEquals("COLLECTED", response.status());
		verify(verificationService).verifyCode("pickup-1", "123456");
		verify(verificationService).consumeCode("pickup-1");
		verify(evidenceStorage, org.mockito.Mockito.times(2)).store(any(), any());
		verify(persistenceService).complete(
				any(CleanCityUserDetails.class), eq("pickup-1"), any(), any(), any());
	}

	@Test
	void removesUploadedObjectsWhenDatabasePersistenceFails() {
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findByIdAndAssignedWorkerId("pickup-1", "worker-1"))
				.thenReturn(Optional.of(arrivedPickup()));
		when(persistenceService.complete(
				any(CleanCityUserDetails.class), eq("pickup-1"), any(), any(), any()))
				.thenThrow(new ApiConflictException("PICKUP_STATE_CONFLICT", "Already complete."));
		doNothing().when(evidenceStorage).delete(any());

		assertThrows(
				ApiConflictException.class,
				() -> service.complete(
						worker(),
						"pickup-1",
						new CompleteCollectionRequest("123456", new BigDecimal("2.50"), CollectionSegregation.MIXED),
						List.of(png("before")),
						List.of(png("after"))));

		verify(evidenceStorage, org.mockito.Mockito.times(2)).delete(any());
		verify(verificationService, never()).consumeCode("pickup-1");
	}

	@Test
	void refusesCompletionWhenThePickupIsNotReady() {
		PickupRequest pickup = arrivedPickup();
		pickup.markCollected();
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findByIdAndAssignedWorkerId("pickup-1", "worker-1"))
				.thenReturn(Optional.of(pickup));

		assertThrows(
				ApiConflictException.class,
				() -> service.complete(
						worker(),
						"pickup-1",
						new CompleteCollectionRequest("123456", new BigDecimal("2.50"), CollectionSegregation.CORRECT),
						List.of(png("before")),
						List.of(png("after"))));

		verify(evidenceStorage, never()).store(any(), any());
	}

	private MultipartFile png(String partName) {
		return new MockMultipartFile(
				partName,
				partName + ".png",
				"image/png",
				new byte[] { (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0 });
	}

	private PickupRequest arrivedPickup() {
		PickupRequest pickup = new PickupRequest(
				"pickup-1",
				"citizen-1",
				1L,
				48L,
				"address-1",
				LocalDate.now().plusDays(1),
				PickupSlot.MORNING,
				"Wet",
				null,
				"key-1");
		pickup.approve();
		pickup.schedule();
		pickup.assignTo("worker-1");
		pickup.startRoute();
		pickup.markArrived();
		return pickup;
	}

	private CleanCityUserDetails worker() {
		return new CleanCityUserDetails(new UserAccount(
				"worker-1",
				"worker@example.com",
				"worker@example.com",
				"{bcrypt}unused-test-hash",
				"Test Worker",
				Role.WORKER,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L));
	}
}
