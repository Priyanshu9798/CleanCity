package com.cleancity.worker.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationStatus;
import com.cleancity.worker.repository.WorkerApplicationEventRepository;
import com.cleancity.worker.repository.WorkerApplicationRepository;

class WorkerApplicationServiceTests {

	private final WorkerApplicationRepository applicationRepository = mock(WorkerApplicationRepository.class);
	private final WorkerApplicationEventRepository eventRepository = mock(WorkerApplicationEventRepository.class);
	private final WorkerApplicationService service =
			new WorkerApplicationService(applicationRepository, eventRepository);

	@Test
	void approvalActivatesVerifiedWorkerAndRecordsDecision() {
		UserAccount worker = workerAccount();
		worker.verifyEmail();
		WorkerApplication application = application(worker);
		application.markEmailVerified();
		when(applicationRepository.findForUpdateById("application-1")).thenReturn(Optional.of(application));

		service.approve(manager(Role.SUPER_ADMIN, null, null), "application-1", null);

		assertEquals(WorkerApplicationStatus.ACTIVE, application.getStatus());
		assertEquals(AccountStatus.ACTIVE, worker.getAccountStatus());
		assertEquals("manager-1", application.getReviewedBy());
		verify(eventRepository).save(any());
	}

	@Test
	void cityAdminCannotReviewApplicationOutsideTheirMunicipality() {
		UserAccount worker = workerAccount();
		worker.verifyEmail();
		WorkerApplication application = application(worker);
		application.markEmailVerified();
		when(applicationRepository.findForUpdateById("application-1")).thenReturn(Optional.of(application));

		assertThrows(
				ApiForbiddenException.class,
				() -> service.reject(
						manager(Role.CITY_ADMIN, 2L, null),
						"application-1",
						new ReviewWorkerApplicationRequest("Not eligible")));

		assertEquals(WorkerApplicationStatus.PENDING, application.getStatus());
		verifyNoInteractions(eventRepository);
	}

	@Test
	void workerCanResubmitOnlyWhenInformationWasRequested() {
		UserAccount worker = workerAccount();
		worker.verifyEmail();
		WorkerApplication application = application(worker);
		application.markEmailVerified();
		application.review(
				WorkerApplicationStatus.NEEDS_INFO,
				"Provide more experience details",
				"manager-1",
				Instant.now());
		when(applicationRepository.findForUpdateByUserId("worker-1")).thenReturn(Optional.of(application));

		service.resubmit(
				new CleanCityUserDetails(worker),
				new SubmitWorkerApplicationRequest("Updated collection experience"));

		assertEquals(WorkerApplicationStatus.PENDING, application.getStatus());
		assertEquals("Updated collection experience", application.getReference());
		assertNull(application.getReviewReason());
		verify(eventRepository).save(any());
	}

	@Test
	void rejectionAndInformationRequestsRequireReasons() {
		UserAccount worker = workerAccount();
		worker.verifyEmail();
		WorkerApplication application = application(worker);
		application.markEmailVerified();
		when(applicationRepository.findForUpdateById("application-1")).thenReturn(Optional.of(application));

		assertThrows(
				com.cleancity.common.api.ApiFieldValidationException.class,
				() -> service.reject(
						manager(Role.SUPER_ADMIN, null, null),
						"application-1",
						new ReviewWorkerApplicationRequest("  ")));

		assertEquals(WorkerApplicationStatus.PENDING, application.getStatus());
		verify(eventRepository, never()).save(any());
	}

	private WorkerApplication application(UserAccount worker) {
		return new WorkerApplication("application-1", worker, "Initial experience");
	}

	private UserAccount workerAccount() {
		return new UserAccount(
				"worker-1",
				"worker@example.com",
				"worker@example.com",
				"{bcrypt}unused-test-hash",
				"Test Worker",
				Role.WORKER,
				AccountStatus.PENDING_VERIFICATION,
				false,
				1L,
				48L);
	}

	private CleanCityUserDetails manager(Role role, Long municipalityId, Long wardId) {
		UserAccount account = new UserAccount(
				"manager-1",
				"manager@example.com",
				"manager@example.com",
				"{bcrypt}unused-test-hash",
				"Test Manager",
				role,
				AccountStatus.ACTIVE,
				true,
				municipalityId,
				wardId);
		return new CleanCityUserDetails(account);
	}
}
