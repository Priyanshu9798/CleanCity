package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.worker.api.WorkerShiftService;

class CollectionVerificationServiceTests {

	private final PickupRequestRepository pickupRepository = mock(PickupRequestRepository.class);
	private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
	private final WorkerShiftService workerShiftService = mock(WorkerShiftService.class);
	private final CollectionOtpStore otpStore = mock(CollectionOtpStore.class);
	private final VerificationEmailSender emailSender = mock(VerificationEmailSender.class);
	private final CollectionVerificationService service = new CollectionVerificationService(
			pickupRepository,
			userRepository,
			workerShiftService,
			otpStore,
			emailSender,
			"test-secret-must-contain-at-least-thirty-two-bytes",
			Duration.ofMinutes(5),
			Duration.ofSeconds(60));

	@Test
	void emailsACodeAndStoresOnlyItsPickupBoundDigest() {
		PickupRequest pickup = arrivedPickup();
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findByIdAndAssignedWorkerId("pickup-1", "worker-1"))
				.thenReturn(Optional.of(pickup));
		when(userRepository.findById("citizen-1")).thenReturn(Optional.of(citizen()));
		when(otpStore.acquireCooldown("pickup-1", Duration.ofSeconds(60))).thenReturn(true);

		service.issueCode(worker(), "pickup-1");

		ArgumentCaptor<String> sentCode = ArgumentCaptor.forClass(String.class);
		verify(emailSender).sendPickupCollectionCodeEmail(
				eq("citizen@example.com"),
				eq("Test Citizen"),
				eq("pickup-1"),
				sentCode.capture(),
				eq(Duration.ofMinutes(5)));
		ArgumentCaptor<String> digest = ArgumentCaptor.forClass(String.class);
		verify(otpStore).storeCodeDigest(eq("pickup-1"), digest.capture(), eq(Duration.ofMinutes(5)));
		assertNotEquals(sentCode.getValue(), digest.getValue());
	}

	@Test
	void enforcesResendCooldown() {
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(true);
		when(pickupRepository.findByIdAndAssignedWorkerId("pickup-1", "worker-1"))
				.thenReturn(Optional.of(arrivedPickup()));
		when(userRepository.findById("citizen-1")).thenReturn(Optional.of(citizen()));
		when(otpStore.acquireCooldown("pickup-1", Duration.ofSeconds(60))).thenReturn(false);

		assertThrows(ApiConflictException.class, () -> service.issueCode(worker(), "pickup-1"));

		verify(emailSender, never()).sendPickupCollectionCodeEmail(anyString(), anyString(), anyString(), anyString(), any());
	}

	@Test
	void rejectsInvalidOrExpiredCodesWithAFieldError() {
		when(otpStore.verify(eq("pickup-1"), anyString(), eq(5))).thenReturn(OtpVerificationResult.INVALID);

		assertThrows(ApiFieldValidationException.class, () -> service.verifyCode("pickup-1", "123456"));
	}

	@Test
	void rejectsAWorkerWithoutAnActiveShift() {
		when(workerShiftService.hasActiveShift("worker-1")).thenReturn(false);

		assertThrows(ApiConflictException.class, () -> service.issueCode(worker(), "pickup-1"));
		verify(pickupRepository, never()).findByIdAndAssignedWorkerId(anyString(), anyString());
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

	private UserAccount citizen() {
		return new UserAccount(
				"citizen-1",
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}unused-test-hash",
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L);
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
