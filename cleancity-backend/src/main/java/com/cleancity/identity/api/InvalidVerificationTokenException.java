package com.cleancity.identity.api;

public class InvalidVerificationTokenException extends RuntimeException {

	public InvalidVerificationTokenException() {
		super("The verification link is invalid or has expired.");
	}
}
