package com.cleancity.scheduling.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.municipality.model.Ward;
import com.cleancity.municipality.repository.WardRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.model.SlotCapacity;
import com.cleancity.scheduling.repository.SlotCapacityRepository;

@ExtendWith(MockitoExtension.class)
class SlotCapacityServiceTests {

	@Mock
	private WardRepository wardRepository;

	@Mock
	private SlotCapacityRepository capacityRepository;

	@InjectMocks
	private SlotCapacityService service;

	@Test
	void cityManagerCanSetDateScopedCapacityWithinTheirMunicipality() {
		LocalDate date = tomorrow();
		Ward ward = ward(48L, 1L);
		when(wardRepository.findForUpdateById(48L)).thenReturn(Optional.of(ward));
		when(capacityRepository.findForUpdate(1L, 48L, date, PickupSlot.MORNING))
				.thenReturn(Optional.empty());
		when(capacityRepository.save(any(SlotCapacity.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		SlotCapacityResponse response = service.configure(
				manager("admin-1", Role.CITY_ADMIN, 1L, null),
				new SlotCapacityRequest(48L, date, "MORNING", 18));

		assertEquals(18, response.capacity());
		assertEquals(18, response.remaining());
		assertEquals("MORNING", response.slotId());
	}

	@Test
	void wardOfficerCannotConfigureAnotherWard() {
		Ward ward = ward(52L, 1L);
		when(wardRepository.findForUpdateById(52L)).thenReturn(Optional.of(ward));

		assertThrows(
				ApiForbiddenException.class,
				() -> service.configure(
						manager("ward-admin", Role.WARD_OFFICER, 1L, 48L),
						new SlotCapacityRequest(52L, tomorrow(), "MORNING", 18)));

		verify(capacityRepository, never()).save(any(SlotCapacity.class));
	}

	@Test
	void capacityCannotBeReducedBelowExistingReservations() {
		LocalDate date = tomorrow();
		SlotCapacity current = mock(SlotCapacity.class);
		Ward ward = ward(48L, 1L);
		when(wardRepository.findForUpdateById(48L)).thenReturn(Optional.of(ward));
		when(capacityRepository.findForUpdate(1L, 48L, date, PickupSlot.MORNING))
				.thenReturn(Optional.of(current));
		when(current.getReservedCount()).thenReturn(7);

		ApiConflictException exception = assertThrows(
				ApiConflictException.class,
				() -> service.configure(
						manager("admin-1", Role.CITY_ADMIN, 1L, null),
						new SlotCapacityRequest(48L, date, "MORNING", 6)));

		assertEquals("CAPACITY_BELOW_RESERVED", exception.getCode());
		verify(capacityRepository, never()).save(any(SlotCapacity.class));
	}

	@Test
	void slotsWithoutManagerConfiguredCapacityAreUnavailable() {
		LocalDate date = tomorrow();
		Ward ward = ward(48L, 1L);
		when(wardRepository.findByIdAndMunicipalityId(48L, 1L))
				.thenReturn(Optional.of(ward));
		when(capacityRepository.findAllByMunicipalityIdAndWardIdAndCollectionDate(1L, 48L, date))
				.thenReturn(List.of());

		List<SlotAvailabilityResponse> availability = service.citizenAvailability(
				manager("citizen-1", Role.CITIZEN, 1L, null),
				48L,
				date);

		assertEquals(3, availability.size());
		assertFalse(availability.get(0).configured());
		assertFalse(availability.get(0).available());
		assertEquals(0, availability.get(0).remaining());
	}

	private LocalDate tomorrow() {
		return LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1);
	}

	private CleanCityUserDetails manager(String id, Role role, Long municipalityId, Long wardId) {
		UserAccount account = new UserAccount(
				id,
				id + "@example.com",
				id + "@example.com",
				"{bcrypt}unused-test-hash",
				"Test Manager",
				role,
				AccountStatus.ACTIVE,
				true,
				municipalityId,
				wardId);
		return new CleanCityUserDetails(account);
	}

	private Ward ward(Long id, Long municipalityId) {
		Ward ward = mock(Ward.class);
		when(ward.getId()).thenReturn(id);
		when(ward.getMunicipalityId()).thenReturn(municipalityId);
		return ward;
	}
}
