package com.cleancity.common.api;

public class ApiForbiddenException extends RuntimeException {

	public ApiForbiddenException() {
		super("You are not allowed to manage this ward.");
	}
}
