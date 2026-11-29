package com.cleancity.pickup.api;

import java.time.Instant;

public record CollectionCodeResponse(Instant expiresAt, long retryAfterSeconds) {
}
