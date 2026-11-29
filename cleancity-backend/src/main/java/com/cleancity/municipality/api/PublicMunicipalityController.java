package com.cleancity.municipality.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/municipalities")
public class PublicMunicipalityController {

	private final PublicMunicipalityService municipalityService;

	public PublicMunicipalityController(PublicMunicipalityService municipalityService) {
		this.municipalityService = municipalityService;
	}

	@GetMapping
	public List<MunicipalityResponse> listMunicipalities() {
		return municipalityService.listMunicipalities();
	}

	@GetMapping("/{municipalityId}/wards")
	public List<WardResponse> listWards(@PathVariable Long municipalityId) {
		return municipalityService.listWards(municipalityId);
	}
}
