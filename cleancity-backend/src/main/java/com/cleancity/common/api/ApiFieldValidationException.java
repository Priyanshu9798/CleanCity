package com.cleancity.common.api;

public class ApiFieldValidationException extends RuntimeException {

	private final String field;

	public ApiFieldValidationException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String getField() {
		return field;
	}
}
