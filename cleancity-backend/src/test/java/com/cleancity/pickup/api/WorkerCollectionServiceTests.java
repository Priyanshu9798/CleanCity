package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.CollectionSegregation;
import com.cleancity.pickup.repository.PickupCollectionRepository;

class WorkerCollectionServiceTests {

	private final PickupCollectionRepository collectionRepository = mock(PickupCollectionRepository.class);
	private final WorkerCollectionService service = new WorkerCollectionService(collectionRepository);

	@Test
	void listsOnlyCollectionsForTheSignedInWorker() {
		WorkerCollectionProjection collection = mock(WorkerCollectionProjection.class);
		when(collection.getPickupId()).thenReturn("pickup-1");
		when(collection.getCollectionDate()).thenReturn(LocalDate.of(2026, 11, 29));
		when(collection.getCategory()).thenReturn("Wet");
		when(collection.getWeightKg()).thenReturn(new BigDecimal("2.50"));
		when(collection.getSegregationStatus()).thenReturn(CollectionSegregation.CORRECT);
		when(collection.getCollectedAt()).thenReturn(Instant.parse("2026-11-29T12:00:00Z"));
		when(collectionRepository.findWorkerCollections(
				"worker-1",
				LocalDate.of(2026, 11, 29),
				PageRequest.of(0, 20)))
				.thenReturn(new PageImpl<>(List.of(collection)));

		WorkerCollectionPageResponse response = service.list(worker(), LocalDate.of(2026, 11, 29), 0, 20);

		assertEquals("pickup-1", response.items().get(0).pickupId());
		assertEquals(new BigDecimal("2.50"), response.items().get(0).weightKg());
		assertEquals("CORRECT", response.items().get(0).segregationStatus());
	}

	@Test
	void nonWorkersCannotReadCollectionHistory() {
		CleanCityUserDetails citizen = new CleanCityUserDetails(new UserAccount(
				"citizen-1",
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}unused-test-hash",
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L));

		assertThrows(ApiForbiddenException.class, () -> service.list(citizen, null, 0, 20));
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
