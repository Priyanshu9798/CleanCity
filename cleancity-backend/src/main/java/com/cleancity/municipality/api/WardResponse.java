package com.cleancity.municipality.api;

import com.cleancity.municipality.model.Ward;

public record WardResponse(Long id, Long municipalityId, String code, String name) {

	public static WardResponse from(Ward ward) {
		return new WardResponse(
				ward.getId(),
				ward.getMunicipalityId(),
				ward.getCode(),
				ward.getName());
	}
}
