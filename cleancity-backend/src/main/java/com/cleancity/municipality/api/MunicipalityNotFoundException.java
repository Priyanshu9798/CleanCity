package com.cleancity.municipality.api;

public class MunicipalityNotFoundException extends RuntimeException {

	public MunicipalityNotFoundException() {
		super("Municipality not found.");
	}
}
