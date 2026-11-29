package com.cleancity.municipality.api;

import com.cleancity.identity.model.Municipality;

public record MunicipalityResponse(Long id, String code, String name) {

	public static MunicipalityResponse from(Municipality municipality) {
		return new MunicipalityResponse(municipality.getId(), municipality.getCode(), municipality.getName());
	}
}
