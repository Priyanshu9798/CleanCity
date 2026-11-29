package com.cleancity.address.api;

public class AddressNotFoundException extends RuntimeException {

	public AddressNotFoundException() {
		super("Address not found.");
	}
}
