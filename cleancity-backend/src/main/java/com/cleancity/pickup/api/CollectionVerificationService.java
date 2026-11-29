package com.cleancity.pickup.api;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.worker.api.WorkerShiftService;

@Service
public class CollectionVerificationService {

	private static final int OTP_DIGITS = 6;
	private static final int MAX_ATTEMPTS = 5;

	private final PickupRequestRepository pickupRepository;
	private final UserAccountRepository userRepository;
	private final WorkerShiftService workerShiftService;
	private final CollectionOtpStore otpStore;
	private final VerificationEmailSender emailSender;
	private final SecureRandom secureRandom;
	private final byte[] hmacSecret;
	private final Duration otpTimeToLive;
	private final Duration resendCooldown;

	public CollectionVerificationService(
			PickupRequestRepository pickupRepository,
			UserAccountRepository userRepository,
			WorkerShiftService workerShiftService,
			CollectionOtpStore otpStore,
			VerificationEmailSender emailSender,
			@Value("${cleancity.collection.otp-hmac-secret}") String hmacSecret,
			@Value("${cleancity.collection.otp-ttl:5m}") Duration otpTimeToLive,
			@Value("${cleancity.collection.otp-resend-cooldown:60s}") Duration resendCooldown) {
		if (hmacSecret == null || hmacSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalArgumentException("COLLECTION_OTP_HASH_SECRET must contain at least 32 bytes.");
		}
		this.pickupRepository = pickupRepository;
		this.userRepository = userRepository;
		this.workerShiftService = workerShiftService;
		this.otpStore = otpStore;
		this.emailSender = emailSender;
		this.secureRandom = new SecureRandom();
		this.hmacSecret = hmacSecret.getBytes(StandardCharsets.UTF_8);
		this.otpTimeToLive = otpTimeToLive;
		this.resendCooldown = resendCooldown;
	}

	@Transactional(readOnly = true)
	public CollectionCodeResponse issueCode(CleanCityUserDetails worker, String pickupId) {
		requireWorkerAndShift(worker);
		PickupRequest pickup = findAssignedPickup(worker, pickupId);
		if (pickup.getStatus() != PickupStatus.ARRIVED) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Collection codes can be sent only after the worker has arrived.");
		}

		var citizen = userRepository.findById(pickup.getUserId())
				.orElseThrow(() -> new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found."));
		if (!otpStore.acquireCooldown(pickupId, resendCooldown)) {
			throw new ApiConflictException(
					"COLLECTION_CODE_COOLDOWN",
					"Wait before requesting another collection code.");
		}

		String code = String.format(
				Locale.ROOT,
				"%06d",
				secureRandom.nextInt((int) Math.pow(10, OTP_DIGITS)));
		otpStore.storeCodeDigest(pickupId, digest(pickupId, code), otpTimeToLive);
		try {
			emailSender.sendPickupCollectionCodeEmail(
					citizen.getEmail(),
					citizen.getDisplayName(),
					pickupId,
					code,
					otpTimeToLive);
		} catch (EmailDeliveryException exception) {
			try {
				otpStore.removeCode(pickupId);
				otpStore.removeCooldown(pickupId);
			} catch (DataAccessException cleanupFailure) {
				exception.addSuppressed(cleanupFailure);
			}
			throw exception;
		}

		return new CollectionCodeResponse(Instant.now().plus(otpTimeToLive), resendCooldown.toSeconds());
	}

	public void verifyCode(String pickupId, String code) {
		OtpVerificationResult result = otpStore.verify(pickupId, digest(pickupId, code), MAX_ATTEMPTS);
		switch (result) {
			case VALID -> {
			}
			case LOCKED -> throw new ApiConflictException(
					"COLLECTION_CODE_ATTEMPTS_EXCEEDED",
					"Too many incorrect codes were entered. Request a new code after the resend cooldown.");
			case INVALID, EXPIRED -> throw new ApiFieldValidationException(
					"code",
					"The collection code is invalid or expired.");
		}
	}

	public void consumeCode(String pickupId) {
		otpStore.removeCode(pickupId);
	}

	private PickupRequest findAssignedPickup(CleanCityUserDetails worker, String pickupId) {
		return pickupRepository.findByIdAndAssignedWorkerId(pickupId, worker.getId())
				.orElseThrow(() -> new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found."));
	}

	private void requireWorkerAndShift(CleanCityUserDetails worker) {
		if (worker.getRole() != Role.WORKER || !worker.isActiveWorker()) {
			throw new ApiForbiddenException();
		}
		if (!workerShiftService.hasActiveShift(worker.getId())) {
			throw new ApiConflictException("WORKER_NOT_ON_SHIFT", "Start a shift before updating assigned tasks.");
		}
	}

	private String digest(String pickupId, String code) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(hmacSecret, "HmacSHA256"));
			byte[] digest = mac.doFinal((pickupId + ":" + code).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (GeneralSecurityException exception) {
			throw new IllegalStateException("Collection code hashing is unavailable.", exception);
		}
	}
}
