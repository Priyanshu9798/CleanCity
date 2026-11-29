package com.cleancity.pickup.api;

import java.time.Duration;

public interface CollectionOtpStore {

	boolean acquireCooldown(String pickupId, Duration cooldown);

	void storeCodeDigest(String pickupId, String digest, Duration timeToLive);

	OtpVerificationResult verify(String pickupId, String candidateDigest, int maximumAttempts);

	void removeCode(String pickupId);

	void removeCooldown(String pickupId);
}
