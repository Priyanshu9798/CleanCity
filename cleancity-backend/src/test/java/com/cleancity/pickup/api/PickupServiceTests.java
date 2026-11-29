package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cleancity.address.api.AddressNotFoundException;
import com.cleancity.address.model.Address;
import com.cleancity.address.repository.AddressRepository;
import com.cleancity.common.api.ApiConflictException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.pickup.repository.PickupStatusEventRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.model.SlotCapacity;
import com.cleancity.scheduling.model.SlotCapacityId;
import com.cleancity.scheduling.repository.SlotCapacityRepository;

@ExtendWith(MockitoExtension.class)
class PickupServiceTests {

	@Mock
	private AddressRepository addressRepository;

	@Mock
	private SlotCapacityRepository capacityRepository;

	@Mock
	private PickupRequestRepository pickupRequestRepository;

	@Mock
	private PickupStatusEventRepository eventRepository;

	@InjectMocks
	private PickupService pickupService;

	@Test
	void createDerivesWardAndTenantFromOwnedAddressAndReservesCapacity() {
		CleanCityUserDetails citizen = citizen();
		LocalDate date = tomorrow();
		Address address = address();
		when(pickupRequestRepository.findByUserIdAndIdempotencyKey("citizen-1", "key-1"))
				.thenReturn(Optional.empty());
		when(addressRepository.findByIdAndUserIdAndMunicipalityId("address-1", "citizen-1", 1L))
				.thenReturn(Optional.of(address));
		when(capacityRepository.findById(any(SlotCapacityId.class)))
				.thenReturn(Optional.of(new SlotCapacity(1L, 48L, date, PickupSlot.MORNING, 2)));
		when(capacityRepository.reserveIfAvailable(1L, 48L, date, "MORNING")).thenReturn(1);
		when(pickupRequestRepository.saveAndFlush(any(PickupRequest.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		PickupResponse response = pickupService.create(
				citizen,
				new CreatePickupRequest("address-1", "Wet", date, "MORNING", null),
				"key-1");

		assertEquals("PENDING", response.status());
		assertEquals(48L, response.wardId());
		verify(capacityRepository).reserveIfAvailable(1L, 48L, date, "MORNING");
		verify(eventRepository).saveAndFlush(any());
	}

	@Test
	void sameIdempotencyKeyAndPayloadReturnsExistingPickupWithoutReservingAgain() {
		CleanCityUserDetails citizen = citizen();
		LocalDate date = tomorrow();
		PickupRequest existing = new PickupRequest(
				"pickup-1", "citizen-1", 1L, 48L, "address-1",
				date, PickupSlot.MORNING, "Wet", null, "key-1");
		when(pickupRequestRepository.findByUserIdAndIdempotencyKey("citizen-1", "key-1"))
				.thenReturn(Optional.of(existing));

		PickupResponse response = pickupService.create(
				citizen,
				new CreatePickupRequest("address-1", "Wet", date, "MORNING", null),
				"key-1");

		assertEquals("pickup-1", response.id());
		verify(capacityRepository, never()).reserveIfAvailable(any(), any(), any(), anyString());
	}

	@Test
	void fullSlotRejectsBookingWithoutWritingRequest() {
		LocalDate date = tomorrow();
		when(pickupRequestRepository.findByUserIdAndIdempotencyKey("citizen-1", "key-1"))
				.thenReturn(Optional.empty());
		when(addressRepository.findByIdAndUserIdAndMunicipalityId("address-1", "citizen-1", 1L))
				.thenReturn(Optional.of(address()));
		when(capacityRepository.findById(any(SlotCapacityId.class)))
				.thenReturn(Optional.of(new SlotCapacity(1L, 48L, date, PickupSlot.MORNING, 1)));
		when(capacityRepository.reserveIfAvailable(1L, 48L, date, "MORNING")).thenReturn(0);

		ApiConflictException exception = assertThrows(
				ApiConflictException.class,
				() -> pickupService.create(
						citizen(),
						new CreatePickupRequest("address-1", "Wet", date, "MORNING", null),
						"key-1"));

		assertEquals("SLOT_FULL", exception.getCode());
		verify(pickupRequestRepository, never()).saveAndFlush(any(PickupRequest.class));
	}

	@Test
	void createRejectsAddressNotOwnedByCitizen() {
		when(pickupRequestRepository.findByUserIdAndIdempotencyKey("citizen-1", "key-1"))
				.thenReturn(Optional.empty());
		when(addressRepository.findByIdAndUserIdAndMunicipalityId("address-1", "citizen-1", 1L))
				.thenReturn(Optional.empty());

		assertThrows(
				AddressNotFoundException.class,
				() -> pickupService.create(
						citizen(),
						new CreatePickupRequest("address-1", "Wet", tomorrow(), "MORNING", null),
						"key-1"));

		verify(capacityRepository, never()).reserveIfAvailable(any(), any(), any(), anyString());
	}

	private LocalDate tomorrow() {
		return LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1);
	}

	private CleanCityUserDetails citizen() {
		UserAccount account = new UserAccount(
				"citizen-1",
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}unused-test-hash",
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				1L,
				null);
		return new CleanCityUserDetails(account);
	}

	private Address address() {
		return new Address("address-1", "citizen-1", 1L, 48L, "Home", "Example Street");
	}
}
