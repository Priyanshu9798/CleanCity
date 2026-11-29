package com.cleancity.worker.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.worker.model.WorkerShift;
import com.cleancity.worker.repository.WorkerShiftRepository;

class WorkerShiftServiceTests {

	private final WorkerShiftRepository shiftRepository = mock(WorkerShiftRepository.class);
	private final PickupRequestRepository pickupRepository = mock(PickupRequestRepository.class);
	private final WorkerShiftService service = new WorkerShiftService(shiftRepository, pickupRepository);

	@Test
	void startingASecondActiveShiftIsRejected() {
		when(shiftRepository.existsByWorkerIdAndEndedAtIsNull("worker-1")).thenReturn(true);

		assertThrows(ApiConflictException.class, () -> service.start(worker()));

		verify(shiftRepository, never()).saveAndFlush(any(WorkerShift.class));
	}

	@Test
	void shiftCannotEndWhileWorkerHasOpenTasks() {
		when(shiftRepository.findActiveForUpdate("worker-1"))
				.thenReturn(Optional.of(new WorkerShift("worker-1", 1L, 48L, Instant.now())));
		when(pickupRepository.countByAssignedWorkerIdAndStatusIn(
				"worker-1",
				java.util.List.of(PickupStatus.ASSIGNED, PickupStatus.ON_THE_WAY, PickupStatus.ARRIVED)))
				.thenReturn(1L);

		assertThrows(ApiConflictException.class, () -> service.end(worker()));

		verify(shiftRepository, never()).saveAndFlush(any(WorkerShift.class));
	}

	@Test
	void endingAnEmptyShiftRecordsItsEndTime() {
		WorkerShift active = new WorkerShift("worker-1", 1L, 48L, Instant.now());
		when(shiftRepository.findActiveForUpdate("worker-1")).thenReturn(Optional.of(active));
		when(pickupRepository.countByAssignedWorkerIdAndStatusIn(any(), any())).thenReturn(0L);

		WorkerShiftResponse response = service.end(worker());

		assertFalse(response.onShift());
		assertNotNull(response.endedAt());
		verify(shiftRepository).saveAndFlush(active);
		assertEquals(active.getEndedAt(), response.endedAt());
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
