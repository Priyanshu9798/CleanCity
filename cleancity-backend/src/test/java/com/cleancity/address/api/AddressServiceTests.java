package com.cleancity.address.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cleancity.address.model.Address;
import com.cleancity.address.repository.AddressRepository;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.municipality.model.Ward;
import com.cleancity.municipality.repository.WardRepository;

@ExtendWith(MockitoExtension.class)
class AddressServiceTests {

	@Mock
	private AddressRepository addressRepository;

	@Mock
	private WardRepository wardRepository;

	@InjectMocks
	private AddressService addressService;

	@Test
	void createDerivesOwnerAndMunicipalityFromAuthenticatedCitizen() {
		CleanCityUserDetails user = citizen("citizen-1", 1L);
		when(wardRepository.findByIdAndMunicipalityId(48L, 1L)).thenReturn(Optional.of(ward(48L, 1L)));
		when(addressRepository.save(any(Address.class))).thenAnswer(invocation -> invocation.getArgument(0));

		AddressResponse response = addressService.create(
				user,
				new AddressRequest(" Home ", " 12 Example Road ", 48L));

		ArgumentCaptor<Address> saved = ArgumentCaptor.forClass(Address.class);
		verify(addressRepository).save(saved.capture());
		assertEquals("citizen-1", saved.getValue().getUserId());
		assertEquals(1L, saved.getValue().getMunicipalityId());
		assertEquals(48L, saved.getValue().getWardId());
		assertEquals("Home", response.label());
		assertEquals("12 Example Road", response.address());
	}

	@Test
	void createRejectsWardFromAnotherMunicipalityBeforeSaving() {
		CleanCityUserDetails user = citizen("citizen-1", 1L);
		when(wardRepository.findByIdAndMunicipalityId(1048L, 1L)).thenReturn(Optional.empty());

		InvalidAddressRequestException exception = assertThrows(
				InvalidAddressRequestException.class,
				() -> addressService.create(
						user,
						new AddressRequest("Home", "12 Example Road", 1048L)));

		assertEquals("wardId", exception.getField());
		verify(addressRepository, never()).save(any(Address.class));
	}

	@Test
	void updateCannotFindAnAddressOwnedByAnotherCitizen() {
		CleanCityUserDetails user = citizen("citizen-1", 1L);
		when(addressRepository.findByIdAndUserIdAndMunicipalityId("address-2", "citizen-1", 1L))
				.thenReturn(Optional.empty());

		assertThrows(
				AddressNotFoundException.class,
				() -> addressService.update(
						user,
						"address-2",
						new AddressRequest("Home", "12 Example Road", 48L)));

		verify(wardRepository, never()).findByIdAndMunicipalityId(any(), any());
	}

	private CleanCityUserDetails citizen(String id, Long municipalityId) {
		UserAccount account = new UserAccount(
				id,
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}unused-test-hash",
				"Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				municipalityId,
				null);
		return new CleanCityUserDetails(account);
	}

	private Ward ward(Long id, Long municipalityId) {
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
				return id.toString();
			}

			@Override
			public String getName() {
				return "Ward " + id + " (Demo)";
			}
		};
	}
}
