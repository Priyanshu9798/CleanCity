package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.CollectionEvidenceType;
import com.cleancity.pickup.model.CollectionSegregation;
import com.cleancity.pickup.model.PickupCollection;
import com.cleancity.pickup.model.PickupCollectionEvidence;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.model.PickupStatusEvent;
import com.cleancity.pickup.repository.PickupCollectionEvidenceRepository;
import com.cleancity.pickup.repository.PickupCollectionRepository;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.pickup.repository.PickupStatusEventRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.repository.SlotCapacityRepository;
import com.cleancity.worker.api.WorkerShiftService;

class CollectionPersistenceServiceTests {

	private final PickupRequestRepository pickupRepository = mock(PickupRequestRepository.class);
	private final PickupStatusEventRepository eventRepository = mock(PickupStatusEventRepository.class);
	private final PickupCollectionRepository collectionRepository = mock(PickupCollectionRepository.class);
	private final PickupCollectionEvidenceRepository evidenceRepository =
			mock(PickupCollectionEvidenceRepository.class);
	private final WorkerShiftService workerShiftService = mock(WorkerShiftService.class);
	private final SlotCapacityRepository capacityRepository = mock(SlotCapacityRepository.class);
	private final CollectionPersistenceService service = new CollectionPersistenceService(
			pickupRepository,
			eventRepository,
			collectionRepository,
			evidenceRepository,
			workerShiftService,
			capacityRepository);

	@Test
	void successfulCollectionReleasesCapacityAndRecordsAnAuditTransition() {
		PickupRequest pickup = arrivedPickup();
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findForWorkerUpdate("pickup-1", "worker-1")).thenReturn(Optional.of(pickup));
		when(capacityRepository.releaseIfReserved(1L, 48L, pickup.getCollectionDate(), "MORNING"))
				.thenReturn(1);
		List<ValidatedCollectionPhoto> photos = List.of(
				photo(CollectionEvidenceType.BEFORE),
				photo(CollectionEvidenceType.AFTER));

		CollectionCompletionResponse response = service.complete(
				worker(),
				"pickup-1",
				new CompleteCollectionRequest("123456", new BigDecimal("2.50"), CollectionSegregation.CORRECT),
				photos,
				List.of("before/object.jpg", "after/object.jpg"));

		assertEquals(PickupStatus.COLLECTED, pickup.getStatus());
		assertEquals("COLLECTED", response.status());
		verify(collectionRepository).saveAndFlush(any(PickupCollection.class));
		verify(evidenceRepository).saveAllAndFlush(any());
		verify(eventRepository).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void capacityMismatchDoesNotCommitTheCollection() {
		PickupRequest pickup = arrivedPickup();
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findForWorkerUpdate("pickup-1", "worker-1")).thenReturn(Optional.of(pickup));
		when(capacityRepository.releaseIfReserved(1L, 48L, pickup.getCollectionDate(), "MORNING"))
				.thenReturn(0);

		assertThrows(
				ApiConflictException.class,
				() -> service.complete(
						worker(),
						"pickup-1",
						new CompleteCollectionRequest("123456", new BigDecimal("2.50"), CollectionSegregation.MIXED),
						List.of(photo(CollectionEvidenceType.BEFORE), photo(CollectionEvidenceType.AFTER)),
						List.of("before/object.jpg", "after/object.jpg")));

		assertEquals(PickupStatus.ARRIVED, pickup.getStatus());
		verify(collectionRepository, never()).saveAndFlush(any(PickupCollection.class));
		verify(evidenceRepository, never()).saveAllAndFlush(any());
	}

	private ValidatedCollectionPhoto photo(CollectionEvidenceType type) {
		return new ValidatedCollectionPhoto(
				new MockMultipartFile(
						type.name().toLowerCase(),
						"image.jpg",
						"image/jpeg",
						new byte[] { (byte) 0xff, (byte) 0xd8, (byte) 0xff }),
				type,
				"image/jpeg",
				"0".repeat(64));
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
