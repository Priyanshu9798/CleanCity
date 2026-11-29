package com.cleancity.address.api;

public class InvalidAddressRequestException extends RuntimeException {

	private final String field;

	public InvalidAddressRequestException(String message, String field) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
