package com.cleancity.municipality.api;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.identity.repository.MunicipalityRepository;
import com.cleancity.municipality.repository.WardRepository;

@Service
public class PublicMunicipalityService {

	private final MunicipalityRepository municipalityRepository;
	private final WardRepository wardRepository;

	public PublicMunicipalityService(
			MunicipalityRepository municipalityRepository,
			WardRepository wardRepository) {
		this.municipalityRepository = municipalityRepository;
		this.wardRepository = wardRepository;
	}

	@Transactional(readOnly = true)
	public List<MunicipalityResponse> listMunicipalities() {
		return municipalityRepository.findAllByOrderByNameAscIdAsc().stream()
				.map(MunicipalityResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<WardResponse> listWards(Long municipalityId) {
		if (!municipalityRepository.existsById(municipalityId)) {
			throw new MunicipalityNotFoundException();
		}
		return wardRepository.findAllByMunicipalityIdOrderByNameAscIdAsc(municipalityId).stream()
				.map(WardResponse::from)
				.toList();
	}
}
