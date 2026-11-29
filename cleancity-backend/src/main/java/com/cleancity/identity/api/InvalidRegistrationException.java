package com.cleancity.identity.api;

public class InvalidRegistrationException extends RuntimeException {

	private final String field;

	public InvalidRegistrationException(String message, String field) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
