package com.cleancity.common.api;

public class ApiNotFoundException extends RuntimeException {

	private final String code;

	public ApiNotFoundException(String code, String message) {
		super(message);
		this.code = code;
	}

	public String getCode() {
		return code;
	}
}
