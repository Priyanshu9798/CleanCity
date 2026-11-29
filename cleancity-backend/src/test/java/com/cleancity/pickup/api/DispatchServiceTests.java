package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.cleancity.worker.api.WorkerShiftService;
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
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.repository.SlotCapacityRepository;

class DispatchServiceTests {

	private final PickupRequestRepository pickupRepository = mock(PickupRequestRepository.class);
	private final PickupStatusEventRepository eventRepository = mock(PickupStatusEventRepository.class);
	private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
	private final SlotCapacityRepository capacityRepository = mock(SlotCapacityRepository.class);
	private final WorkerShiftService workerShiftService = mock(WorkerShiftService.class);
	private final DispatchService service =
			new DispatchService(
					pickupRepository,
					eventRepository,
					userRepository,
					capacityRepository,
					workerShiftService);

	@org.junit.jupiter.api.BeforeEach
	void activeWorkerHasAnActiveShiftByDefault() {
		when(workerShiftService.hasActiveShift(any())).thenReturn(true);
	}

	@Test
	void managersMustApproveThenScheduleBeforeAssignment() {
		PickupRequest pickup = pickup(PickupStatus.PENDING);
		when(pickupRepository.findForManagerUpdate("pickup-1", 1L, 48L))
				.thenReturn(Optional.of(pickup));
		when(pickupRepository.findDispatchProjectionById("pickup-1"))
				.thenAnswer(invocation -> projection(pickup.getStatus(), pickup.getAssignedWorkerId()));

		service.approve(manager(Role.WARD_OFFICER, 1L, 48L), "pickup-1");
		assertEquals(PickupStatus.APPROVED, pickup.getStatus());
		verify(eventRepository).saveAndFlush(any(PickupStatusEvent.class));

		service.schedule(manager(Role.WARD_OFFICER, 1L, 48L), "pickup-1");
		assertEquals(PickupStatus.SCHEDULED, pickup.getStatus());
		verify(eventRepository, org.mockito.Mockito.times(2)).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void assignmentRequiresAnActiveVerifiedWorkerFromTheSameWard() {
		PickupRequest pickup = pickup(PickupStatus.SCHEDULED);
		UserAccount worker = worker("worker-1", 1L, 48L);
		when(pickupRepository.findForManagerUpdate("pickup-1", 1L, null))
				.thenReturn(Optional.of(pickup));
		when(userRepository.findActiveWorkerForAssignment(
				"worker-1",
				Role.WORKER,
				AccountStatus.ACTIVE,
				1L,
				48L))
				.thenReturn(Optional.of(worker));
		when(pickupRepository.findDispatchProjectionById("pickup-1"))
				.thenAnswer(invocation -> projection(pickup.getStatus(), pickup.getAssignedWorkerId()));

		PickupDispatchResponse response = service.assign(
				manager(Role.CITY_ADMIN, 1L, null),
				"pickup-1",
				new AssignPickupRequest(" worker-1 "));

		assertEquals(PickupStatus.ASSIGNED, pickup.getStatus());
		assertEquals("worker-1", pickup.getAssignedWorkerId());
		assertEquals("worker-1", response.assignedWorkerId());
		verify(eventRepository).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void retryingTheSameAssignmentDoesNotAddAnotherAuditEvent() {
		PickupRequest pickup = pickup(PickupStatus.ASSIGNED);
		UserAccount worker = worker("worker-1", 1L, 48L);
		when(pickupRepository.findForManagerUpdate("pickup-1", null, null))
				.thenReturn(Optional.of(pickup));
		when(userRepository.findActiveWorkerForAssignment(
				"worker-1",
				Role.WORKER,
				AccountStatus.ACTIVE,
				1L,
				48L))
				.thenReturn(Optional.of(worker));
		when(pickupRepository.findDispatchProjectionById("pickup-1"))
				.thenAnswer(invocation -> projection(pickup.getStatus(), pickup.getAssignedWorkerId()));

		service.assign(
				manager(Role.SUPER_ADMIN, null, null),
				"pickup-1",
				new AssignPickupRequest("worker-1"));

		verify(pickupRepository, never()).saveAndFlush(any(PickupRequest.class));
		verify(eventRepository, never()).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void wardOfficerCannotSeePickupOutsideAssignedWard() {
		when(pickupRepository.findForManagerUpdate("pickup-2", 1L, 48L))
				.thenReturn(Optional.empty());

		assertThrows(
				ApiNotFoundException.class,
				() -> service.approve(manager(Role.WARD_OFFICER, 1L, 48L), "pickup-2"));

		verify(pickupRepository, never()).saveAndFlush(any(PickupRequest.class));
		verify(eventRepository, never()).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void inactiveOrOutOfWardWorkerCannotBeAssigned() {
		PickupRequest pickup = pickup(PickupStatus.SCHEDULED);
		when(pickupRepository.findForManagerUpdate("pickup-1", null, null))
				.thenReturn(Optional.of(pickup));
		when(userRepository.findActiveWorkerForAssignment(
				"worker-2",
				Role.WORKER,
				AccountStatus.ACTIVE,
				1L,
				48L))
				.thenReturn(Optional.empty());

		assertThrows(
				ApiFieldValidationException.class,
				() -> service.assign(
						manager(Role.SUPER_ADMIN, null, null),
						"pickup-1",
						new AssignPickupRequest("worker-2")));

		assertEquals(PickupStatus.SCHEDULED, pickup.getStatus());
		verify(pickupRepository, never()).saveAndFlush(any(PickupRequest.class));
	}

	@Test
	void workerCanOnlyAdvanceTheirAssignedTaskThroughOrderedStates() {
		CleanCityUserDetails worker = new CleanCityUserDetails(worker("worker-1", 1L, 48L));
		PickupRequest pickup = pickup(PickupStatus.ASSIGNED);
		pickup.assignTo("worker-1");
		when(pickupRepository.findForWorkerUpdate("pickup-1", "worker-1"))
				.thenReturn(Optional.of(pickup));

		service.startRoute(worker, "pickup-1");
		assertEquals(PickupStatus.ON_THE_WAY, pickup.getStatus());

		service.markArrived(worker, "pickup-1");
		assertEquals(PickupStatus.ARRIVED, pickup.getStatus());
		verify(eventRepository, org.mockito.Mockito.times(2)).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void workerCannotAccessAnotherWorkersTask() {
		CleanCityUserDetails worker = new CleanCityUserDetails(worker("worker-2", 1L, 48L));
		when(pickupRepository.findForWorkerUpdate("pickup-1", "worker-2"))
				.thenReturn(Optional.empty());

		assertThrows(
				ApiNotFoundException.class,
				() -> service.startRoute(worker, "pickup-1"));

		verify(eventRepository, never()).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void workerMustStartAShiftBeforeChangingTaskState() {
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(false);

		assertThrows(
				ApiConflictException.class,
				() -> service.startRoute(
						new CleanCityUserDetails(worker("worker-1", 1L, 48L)),
						"pickup-1"));

		verify(pickupRepository, never()).findForWorkerUpdate(any(), any());
		verify(eventRepository, never()).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void failedTaskRequiresReasonAndReleasesCapacityBeforeTransition() {
		CleanCityUserDetails worker = new CleanCityUserDetails(worker("worker-1", 1L, 48L));
		PickupRequest pickup = pickup(PickupStatus.ARRIVED);
		pickup.assignTo("worker-1");
		pickup.startRoute();
		pickup.markArrived();
		when(pickupRepository.findForWorkerUpdate("pickup-1", "worker-1"))
				.thenReturn(Optional.of(pickup));
		when(capacityRepository.releaseIfReserved(1L, 48L, pickup.getCollectionDate(), "MORNING"))
				.thenReturn(1);

		service.fail(worker, "pickup-1", new FailPickupRequest("Unable to access the premises"));

		assertEquals(PickupStatus.FAILED, pickup.getStatus());
		verify(capacityRepository).releaseIfReserved(1L, 48L, pickup.getCollectionDate(), "MORNING");
		ArgumentCaptor<PickupStatusEvent> eventCaptor = ArgumentCaptor.forClass(PickupStatusEvent.class);
		verify(eventRepository).saveAndFlush(eventCaptor.capture());
		assertEquals("Unable to access the premises", eventCaptor.getValue().getReason());
	}

	@Test
	void capacityMismatchDoesNotMarkPickupFailed() {
		CleanCityUserDetails worker = new CleanCityUserDetails(worker("worker-1", 1L, 48L));
		PickupRequest pickup = pickup(PickupStatus.ASSIGNED);
		pickup.assignTo("worker-1");
		when(pickupRepository.findForWorkerUpdate("pickup-1", "worker-1"))
				.thenReturn(Optional.of(pickup));
		when(capacityRepository.releaseIfReserved(1L, 48L, pickup.getCollectionDate(), "MORNING"))
				.thenReturn(0);

		assertThrows(
				ApiConflictException.class,
				() -> service.fail(worker, "pickup-1", new FailPickupRequest("Could not complete")));

		assertEquals(PickupStatus.ASSIGNED, pickup.getStatus());
		verify(eventRepository, never()).saveAndFlush(any(PickupStatusEvent.class));
	}

	@Test
	void nonManagersCannotListDispatchRequests() {
		assertThrows(
				ApiForbiddenException.class,
				() -> service.listRequests(manager(Role.CITIZEN, 1L, null), null, null, null, 0, 20));
	}

	private PickupRequest pickup(PickupStatus status) {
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
		if (status == PickupStatus.APPROVED) {
			pickup.approve();
		} else if (status == PickupStatus.SCHEDULED) {
			pickup.approve();
			pickup.schedule();
		} else if (status == PickupStatus.ASSIGNED) {
			pickup.approve();
			pickup.schedule();
			pickup.assignTo("worker-1");
		} else if (status == PickupStatus.ON_THE_WAY) {
			pickup.approve();
			pickup.schedule();
			pickup.assignTo("worker-1");
			pickup.startRoute();
		} else if (status == PickupStatus.ARRIVED) {
			pickup.approve();
			pickup.schedule();
			pickup.assignTo("worker-1");
			pickup.startRoute();
			pickup.markArrived();
		}
		return pickup;
	}

	private UserAccount worker(String id, Long municipalityId, Long wardId) {
		return new UserAccount(
				id,
				id + "@example.com",
				id + "@example.com",
				"{bcrypt}unused-test-hash",
				"Test Worker",
				Role.WORKER,
				AccountStatus.ACTIVE,
				true,
				municipalityId,
				wardId);
	}

	private CleanCityUserDetails manager(Role role, Long municipalityId, Long wardId) {
		return new CleanCityUserDetails(new UserAccount(
				"manager-1",
				"manager@example.com",
				"manager@example.com",
				"{bcrypt}unused-test-hash",
				"Test Manager",
				role,
				AccountStatus.ACTIVE,
				true,
				municipalityId,
				wardId));
	}

	private Optional<PickupDispatchProjection> projection(PickupStatus status, String assignedWorkerId) {
		PickupDispatchProjection projection = mock(PickupDispatchProjection.class);
		when(projection.getId()).thenReturn("pickup-1");
		when(projection.getCitizenId()).thenReturn("citizen-1");
		when(projection.getCitizenName()).thenReturn("Test Citizen");
		when(projection.getAddressId()).thenReturn("address-1");
		when(projection.getAddressLabel()).thenReturn("Home");
		when(projection.getAddressLine()).thenReturn("Example Street");
		when(projection.getMunicipalityId()).thenReturn(1L);
		when(projection.getWardId()).thenReturn(48L);
		when(projection.getCategory()).thenReturn("Wet");
		when(projection.getDate()).thenReturn(LocalDate.now().plusDays(1));
		when(projection.getSlot()).thenReturn(PickupSlot.MORNING);
		when(projection.getStatus()).thenReturn(status);
		when(projection.getAssignedWorkerId()).thenReturn(assignedWorkerId);
		return Optional.of(projection);
	}
}
