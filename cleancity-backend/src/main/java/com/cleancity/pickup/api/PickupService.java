package com.cleancity.pickup.api;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.address.api.AddressNotFoundException;
import com.cleancity.address.model.Address;
import com.cleancity.address.repository.AddressRepository;
import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.model.PickupStatusEvent;
import com.cleancity.pickup.repository.PickupRequestRepository;
import com.cleancity.pickup.repository.PickupStatusEventRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.model.SlotCapacity;
import com.cleancity.scheduling.model.SlotCapacityId;
import com.cleancity.scheduling.repository.SlotCapacityRepository;

@Service
public class PickupService {

	private static final ZoneId MUNICIPAL_TIME_ZONE = ZoneId.of("Asia/Kolkata");
	private static final List<PickupStatus> TERMINAL_STATUSES = List.of(
			PickupStatus.COLLECTED,
			PickupStatus.CANCELLED,
			PickupStatus.FAILED);

	private final AddressRepository addressRepository;
	private final SlotCapacityRepository capacityRepository;
	private final PickupRequestRepository pickupRequestRepository;
	private final PickupStatusEventRepository eventRepository;

	public PickupService(
			AddressRepository addressRepository,
			SlotCapacityRepository capacityRepository,
			PickupRequestRepository pickupRequestRepository,
			PickupStatusEventRepository eventRepository) {
		this.addressRepository = addressRepository;
		this.capacityRepository = capacityRepository;
		this.pickupRequestRepository = pickupRequestRepository;
		this.eventRepository = eventRepository;
	}

	@Transactional
	public PickupResponse create(
			CleanCityUserDetails citizen,
			CreatePickupRequest request,
			String idempotencyKey) {
		String key = idempotencyKey.trim();
		String addressId = request.addressId().trim();
		String category = request.category().trim();
		String notes = normalizeNotes(request.notes());
		PickupSlot slot = parseSlot(request.slotId());

		PickupRequest priorRequest = pickupRequestRepository
				.findByUserIdAndIdempotencyKey(citizen.getId(), key)
				.orElse(null);
		if (priorRequest != null) {
			if (sameRequest(priorRequest, addressId, category, request.date(), slot, notes)) {
				return responseWithHistory(priorRequest);
			}
			throw new ApiConflictException(
					"IDEMPOTENCY_KEY_REUSED",
					"Use a new idempotency key for a different pickup request.");
		}

		validateDate(request.date());
		Address address = addressRepository
				.findByIdAndUserIdAndMunicipalityId(
						addressId,
						citizen.getId(),
						citizen.getMunicipalityId())
				.orElseThrow(AddressNotFoundException::new);

		if (pickupRequestRepository.existsByUserIdAndAddressIdAndCollectionDateAndStatusNotIn(
				citizen.getId(),
				addressId,
				request.date(),
				TERMINAL_STATUSES)) {
			throw new ApiConflictException(
					"ACTIVE_PICKUP_EXISTS",
					"An active pickup already exists for this address and date.");
		}

		reserveSlot(
				address.getMunicipalityId(),
				address.getWardId(),
				request.date(),
				slot);
		PickupRequest pickup = new PickupRequest(
				UUID.randomUUID().toString(),
				citizen.getId(),
				address.getMunicipalityId(),
				address.getWardId(),
				address.getId(),
				request.date(),
				slot,
				category,
				notes,
				key);
		pickupRequestRepository.saveAndFlush(pickup);
		eventRepository.saveAndFlush(PickupStatusEvent.created(pickup, citizen.getId()));
		return responseWithHistory(pickup);
	}

	@Transactional(readOnly = true)
	public PickupPageResponse list(
			CleanCityUserDetails citizen,
			String statusFilter,
			int pageNumber,
			int pageSize) {
		PickupStatus status = parseStatus(statusFilter);
		PageRequest pageRequest = PageRequest.of(pageNumber, pageSize);
		Page<PickupRequest> result = status == null
				? pickupRequestRepository.findAllByUserIdAndMunicipalityIdOrderByCreatedAtDescIdAsc(
						citizen.getId(),
						citizen.getMunicipalityId(),
						pageRequest)
				: pickupRequestRepository.findAllByUserIdAndMunicipalityIdAndStatusOrderByCreatedAtDescIdAsc(
						citizen.getId(),
						citizen.getMunicipalityId(),
						status,
						pageRequest);
		return new PickupPageResponse(
				result.getContent().stream().map(request -> PickupResponse.from(request, List.of())).toList(),
				result.getNumber(),
				result.getSize(),
				result.getTotalElements(),
				result.getTotalPages());
	}

	@Transactional(readOnly = true)
	public PickupResponse get(CleanCityUserDetails citizen, String id) {
		return responseWithHistory(findOwned(citizen, id));
	}

	@Transactional
	public PickupResponse cancel(CleanCityUserDetails citizen, String id) {
		PickupRequest pickup = findOwnedForUpdate(citizen, id);
		if (!pickup.getStatus().canBeChangedByCitizen()) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Only pending or approved pickups can be cancelled.");
		}

		PickupStatus previousStatus = pickup.getStatus();
		releaseSlot(pickup);
		pickup.cancel();
		pickupRequestRepository.saveAndFlush(pickup);
		eventRepository.saveAndFlush(PickupStatusEvent.cancelled(
				pickup,
				citizen.getId(),
				previousStatus));
		return responseWithHistory(pickup);
	}

	@Transactional
	public PickupResponse reschedule(
			CleanCityUserDetails citizen,
			String id,
			ReschedulePickupRequest request) {
		PickupRequest pickup = findOwnedForUpdate(citizen, id);
		if (!pickup.getStatus().canBeChangedByCitizen()) {
			throw new ApiConflictException(
					"PICKUP_STATE_CONFLICT",
					"Only pending or approved pickups can be rescheduled.");
		}
		validateDate(request.date());
		PickupSlot newSlot = parseSlot(request.slotId());
		if (pickupRequestRepository.existsByUserIdAndAddressIdAndCollectionDateAndStatusNotInAndIdNot(
				citizen.getId(),
				pickup.getAddressId(),
				request.date(),
				TERMINAL_STATUSES,
				pickup.getId())) {
			throw new ApiConflictException(
					"ACTIVE_PICKUP_EXISTS",
					"An active pickup already exists for this address and date.");
		}

		PickupStatus previousStatus = pickup.getStatus();
		LocalDate previousDate = pickup.getCollectionDate();
		PickupSlot previousSlot = pickup.getSlot();
		boolean capacityChanged = !previousDate.equals(request.date()) || previousSlot != newSlot;
		if (capacityChanged) {
			reserveSlot(pickup.getMunicipalityId(), pickup.getWardId(), request.date(), newSlot);
			releaseSlot(pickup);
		}
		pickup.reschedule(request.date(), newSlot);
		pickupRequestRepository.saveAndFlush(pickup);
		eventRepository.saveAndFlush(PickupStatusEvent.rescheduled(
				pickup,
				citizen.getId(),
				previousStatus,
				previousDate,
				previousSlot));
		return responseWithHistory(pickup);
	}

	private void reserveSlot(Long municipalityId, Long wardId, LocalDate date, PickupSlot slot) {
		SlotCapacityId id = new SlotCapacityId(municipalityId, wardId, date, slot);
		if (capacityRepository.findById(id).isEmpty()) {
			throw new ApiConflictException(
					"SLOT_UNAVAILABLE",
					"This ward and slot have no capacity configured for the selected date.");
		}
		if (capacityRepository.reserveIfAvailable(municipalityId, wardId, date, slot.name()) != 1) {
			throw new ApiConflictException("SLOT_FULL", "Collection slot is full.");
		}
	}

	private void releaseSlot(PickupRequest pickup) {
		int released = capacityRepository.releaseIfReserved(
				pickup.getMunicipalityId(),
				pickup.getWardId(),
				pickup.getCollectionDate(),
				pickup.getSlot().name());
		if (released != 1) {
			throw new ApiConflictException(
					"CAPACITY_RESERVATION_MISMATCH",
					"Pickup capacity could not be released; contact an administrator.");
		}
	}

	private PickupRequest findOwned(CleanCityUserDetails citizen, String id) {
		return pickupRequestRepository
				.findByIdAndUserIdAndMunicipalityId(id, citizen.getId(), citizen.getMunicipalityId())
				.orElseThrow(() -> new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found."));
	}

	private PickupRequest findOwnedForUpdate(CleanCityUserDetails citizen, String id) {
		return pickupRequestRepository
				.findForUpdateByIdAndUserIdAndMunicipalityId(
						id,
						citizen.getId(),
						citizen.getMunicipalityId())
				.orElseThrow(() -> new ApiNotFoundException("PICKUP_NOT_FOUND", "Pickup request not found."));
	}

	private PickupResponse responseWithHistory(PickupRequest pickup) {
		return PickupResponse.from(
				pickup,
				eventRepository.findAllByPickupRequestIdOrderByCreatedAtAscIdAsc(pickup.getId()));
	}

	private boolean sameRequest(
			PickupRequest prior,
			String addressId,
			String category,
			LocalDate date,
			PickupSlot slot,
			String notes) {
		return Objects.equals(prior.getAddressId(), addressId)
				&& Objects.equals(prior.getCategory(), category)
				&& Objects.equals(prior.getCollectionDate(), date)
				&& prior.getSlot() == slot
				&& Objects.equals(prior.getNotes(), notes);
	}

	private String normalizeNotes(String notes) {
		if (notes == null || notes.isBlank()) {
			return null;
		}
		return notes.trim();
	}

	private PickupSlot parseSlot(String slotId) {
		return PickupSlot.fromCode(slotId)
				.orElseThrow(() -> new ApiFieldValidationException(
						"slotId",
						"Choose MORNING, AFTERNOON or EVENING."));
	}

	private PickupStatus parseStatus(String status) {
		if (status == null || status.isBlank()) {
			return null;
		}
		try {
			return PickupStatus.valueOf(status.trim().toUpperCase(java.util.Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ApiFieldValidationException("status", "Choose a valid pickup status.");
		}
	}

	private void validateDate(LocalDate date) {
		if (date.isBefore(LocalDate.now(MUNICIPAL_TIME_ZONE))) {
			throw new ApiFieldValidationException("date", "Choose today or a future collection date.");
		}
	}
}
