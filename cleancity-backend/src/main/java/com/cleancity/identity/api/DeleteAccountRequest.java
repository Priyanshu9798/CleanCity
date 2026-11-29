package com.cleancity.identity.api;

import jakarta.validation.constraints.Size;

public record DeleteAccountRequest(
		@Size(max = 500) String reason) {}
