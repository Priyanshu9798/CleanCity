package com.cleancity.municipality.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cleancity.identity.model.Municipality;
import com.cleancity.identity.repository.MunicipalityRepository;
import com.cleancity.municipality.model.Ward;
import com.cleancity.municipality.repository.WardRepository;

@ExtendWith(MockitoExtension.class)
class PublicMunicipalityServiceTests {

	@Mock
	private MunicipalityRepository municipalityRepository;

	@Mock
	private WardRepository wardRepository;

	@InjectMocks
	private PublicMunicipalityService service;

	@Test
	void listMunicipalitiesMapsStablePublicFields() {
		when(municipalityRepository.findAllByOrderByNameAscIdAsc())
				.thenReturn(List.of(municipality(1L, "BHOPAL-DEMO", "Bhopal (Demo)")));

		List<MunicipalityResponse> response = service.listMunicipalities();

		assertEquals(List.of(new MunicipalityResponse(1L, "BHOPAL-DEMO", "Bhopal (Demo)")), response);
	}

	@Test
	void listWardsQueriesOnlyRequestedMunicipality() {
		when(municipalityRepository.existsById(2L)).thenReturn(true);
		when(wardRepository.findAllByMunicipalityIdOrderByNameAscIdAsc(2L))
				.thenReturn(List.of(ward(1048L, 2L, "48", "Ward 48 (Demo)")));

		List<WardResponse> response = service.listWards(2L);

		assertEquals(List.of(new WardResponse(1048L, 2L, "48", "Ward 48 (Demo)")), response);
	}

	@Test
	void listWardsRejectsUnknownMunicipality() {
		assertEquals(
				"Municipality not found.",
				org.junit.jupiter.api.Assertions.assertThrows(
						MunicipalityNotFoundException.class,
						() -> service.listWards(999L)).getMessage());
	}

	private Municipality municipality(Long id, String code, String name) {
		return new Municipality() {
			@Override
			public Long getId() {
				return id;
			}

			@Override
			public String getCode() {
				return code;
			}

			@Override
			public String getName() {
				return name;
			}
		};
	}

	private Ward ward(Long id, Long municipalityId, String code, String name) {
		return new Ward() {
			@Override
			public Long getId() {
				return id;
			}

			@Override
			public Long getMunicipalityId() {
				return municipalityId;
			}

			@Override
			public String getCode() {
				return code;
			}

			@Override
			public String getName() {
				return name;
			}
		};
	}
}
