package com.cleancity.identity.api;

public record AdminInvitationAcceptedResponse(String message) {

	public static AdminInvitationAcceptedResponse accepted() {
		return new AdminInvitationAcceptedResponse("Invitation accepted. You can now sign in.");
	}
}
