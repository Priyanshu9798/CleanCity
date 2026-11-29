package com.cleancity.pickup.api;

import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

@Component
public class RedisCollectionOtpStore implements CollectionOtpStore {

	private static final DefaultRedisScript<Long> VERIFY_SCRIPT = new DefaultRedisScript<>("""
			local expected = redis.call('GET', KEYS[1])
			if not expected then
				return -2
			end
			if expected == ARGV[1] then
				return 1
			end
			local attempts = redis.call('INCR', KEYS[2])
			if attempts == 1 then
				redis.call('EXPIRE', KEYS[2], tonumber(ARGV[2]))
			end
			if attempts >= tonumber(ARGV[2]) then
				redis.call('DEL', KEYS[1], KEYS[2])
				return -1
			end
			return 0
			""", Long.class);

	private final StringRedisTemplate redisTemplate;

	public RedisCollectionOtpStore(StringRedisTemplate redisTemplate) {
		this.redisTemplate = redisTemplate;
	}

	@Override
	public boolean acquireCooldown(String pickupId, Duration cooldown) {
		return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(
				cooldownKey(pickupId),
				"1",
				cooldown));
	}

	@Override
	public void storeCodeDigest(String pickupId, String digest, Duration timeToLive) {
		redisTemplate.opsForValue().set(codeKey(pickupId), digest, timeToLive);
		redisTemplate.opsForValue().set(attemptsKey(pickupId), "0", timeToLive);
	}

	@Override
	public OtpVerificationResult verify(String pickupId, String candidateDigest, int maximumAttempts) {
		Long result = redisTemplate.execute(
				VERIFY_SCRIPT,
				List.of(codeKey(pickupId), attemptsKey(pickupId)),
				candidateDigest,
				Integer.toString(maximumAttempts));
		if (result == null) {
			throw new IllegalStateException("Redis did not return a collection code verification result.");
		}
		return switch (result.intValue()) {
			case 1 -> OtpVerificationResult.VALID;
			case 0 -> OtpVerificationResult.INVALID;
			case -1 -> OtpVerificationResult.LOCKED;
			case -2 -> OtpVerificationResult.EXPIRED;
			default -> throw new IllegalStateException("Redis returned an unknown collection code result.");
		};
	}

	@Override
	public void removeCode(String pickupId) {
		redisTemplate.delete(List.of(codeKey(pickupId), attemptsKey(pickupId)));
	}

	@Override
	public void removeCooldown(String pickupId) {
		redisTemplate.delete(cooldownKey(pickupId));
	}

	private String codeKey(String pickupId) {
		return "cleancity:collection:otp:{" + pickupId + "}:digest";
	}

	private String attemptsKey(String pickupId) {
		return "cleancity:collection:otp:{" + pickupId + "}:attempts";
	}

	private String cooldownKey(String pickupId) {
		return "cleancity:collection:otp:{" + pickupId + "}:cooldown";
	}
}
