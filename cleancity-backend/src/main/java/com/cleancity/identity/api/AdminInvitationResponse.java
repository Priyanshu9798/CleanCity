package com.cleancity.identity.api;

import java.time.Instant;

public record AdminInvitationResponse(AdminUserResponse user, Instant expiresAt) {
}
