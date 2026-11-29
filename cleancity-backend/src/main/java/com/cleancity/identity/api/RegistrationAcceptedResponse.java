package com.cleancity.identity.api;

public record RegistrationAcceptedResponse(String message) {

	public static RegistrationAcceptedResponse generic() {
		return new RegistrationAcceptedResponse(
				"If the account is eligible, verification instructions will be sent.");
	}
}
