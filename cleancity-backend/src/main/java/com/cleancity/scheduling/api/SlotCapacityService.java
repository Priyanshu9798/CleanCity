package com.cleancity.scheduling.api;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.municipality.model.Ward;
import com.cleancity.municipality.repository.WardRepository;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.model.SlotCapacity;
import com.cleancity.scheduling.model.SlotCapacityId;
import com.cleancity.scheduling.repository.SlotCapacityRepository;

@Service
public class SlotCapacityService {

	private static final ZoneId MUNICIPAL_TIME_ZONE = ZoneId.of("Asia/Kolkata");

	private final WardRepository wardRepository;
	private final SlotCapacityRepository capacityRepository;

	public SlotCapacityService(WardRepository wardRepository, SlotCapacityRepository capacityRepository) {
		this.wardRepository = wardRepository;
		this.capacityRepository = capacityRepository;
	}

	@Transactional
	public SlotCapacityResponse configure(CleanCityUserDetails manager, SlotCapacityRequest request) {
		validateDate(request.date());
		PickupSlot slot = parseSlot(request.slotId());
		Ward ward = findWardForUpdate(request.wardId());
		ensureManagerScope(manager, ward);

		SlotCapacity capacity = capacityRepository.findForUpdate(
						ward.getMunicipalityId(),
						ward.getId(),
						request.date(),
						slot)
				.orElse(null);
		if (capacity == null) {
			capacity = capacityRepository.save(new SlotCapacity(
					ward.getMunicipalityId(),
					ward.getId(),
					request.date(),
					slot,
					request.capacity()));
		} else {
			if (request.capacity() < capacity.getReservedCount()) {
				throw new ApiConflictException(
						"CAPACITY_BELOW_RESERVED",
						"Capacity cannot be lower than the number of existing bookings.");
			}
			capacity.setMaxCapacity(request.capacity());
			capacityRepository.save(capacity);
		}
		return SlotCapacityResponse.from(capacity);
	}

	@Transactional(readOnly = true)
	public List<SlotAvailabilityResponse> citizenAvailability(
			CleanCityUserDetails citizen,
			Long wardId,
			LocalDate date) {
		validateDate(date);
		Ward ward = wardRepository.findByIdAndMunicipalityId(wardId, citizen.getMunicipalityId())
				.orElseThrow(() -> new ApiNotFoundException("WARD_NOT_FOUND", "Ward not found."));
		return availabilityFor(ward, date);
	}

	@Transactional(readOnly = true)
	public List<SlotAvailabilityResponse> managerAvailability(
			CleanCityUserDetails manager,
			Long wardId,
			LocalDate date) {
		validateDate(date);
		Ward ward = wardRepository.findById(wardId)
				.orElseThrow(() -> new ApiNotFoundException("WARD_NOT_FOUND", "Ward not found."));
		ensureManagerScope(manager, ward);
		return availabilityFor(ward, date);
	}

	private List<SlotAvailabilityResponse> availabilityFor(Ward ward, LocalDate date) {
		Map<PickupSlot, SlotCapacity> capacityBySlot = new EnumMap<>(PickupSlot.class);
		capacityRepository.findAllByMunicipalityIdAndWardIdAndCollectionDate(
						ward.getMunicipalityId(),
						ward.getId(),
						date)
				.forEach(capacity -> capacityBySlot.put(capacity.getSlot(), capacity));
		return PickupSlot.orderedValues().stream()
				.map(slot -> SlotAvailabilityResponse.from(
						ward.getId(),
						date,
						slot,
						capacityBySlot.get(slot)))
				.toList();
	}

	private Ward findWardForUpdate(Long wardId) {
		return wardRepository.findForUpdateById(wardId)
				.orElseThrow(() -> new ApiNotFoundException("WARD_NOT_FOUND", "Ward not found."));
	}

	private void ensureManagerScope(CleanCityUserDetails manager, Ward ward) {
		boolean allowed = switch (manager.getRole()) {
			case SUPER_ADMIN -> true;
			case CITY_ADMIN -> Objects.equals(manager.getMunicipalityId(), ward.getMunicipalityId());
			case WARD_OFFICER -> Objects.equals(manager.getMunicipalityId(), ward.getMunicipalityId())
					&& Objects.equals(manager.getWardId(), ward.getId());
			default -> false;
		};
		if (!allowed) {
			throw new ApiForbiddenException();
		}
	}

	private void validateDate(LocalDate date) {
		if (date.isBefore(LocalDate.now(MUNICIPAL_TIME_ZONE))) {
			throw new ApiFieldValidationException("date", "Choose today or a future collection date.");
		}
	}

	private PickupSlot parseSlot(String slotId) {
		return PickupSlot.fromCode(slotId)
				.orElseThrow(() -> new ApiFieldValidationException(
						"slotId",
						"Choose MORNING, AFTERNOON or EVENING."));
	}
}
