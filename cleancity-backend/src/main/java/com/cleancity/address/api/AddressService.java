package com.cleancity.address.api;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.address.model.Address;
import com.cleancity.address.repository.AddressRepository;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.municipality.repository.WardRepository;

@Service
public class AddressService {

	private final AddressRepository addressRepository;
	private final WardRepository wardRepository;

	public AddressService(AddressRepository addressRepository, WardRepository wardRepository) {
		this.addressRepository = addressRepository;
		this.wardRepository = wardRepository;
	}

	@Transactional(readOnly = true)
	public List<AddressResponse> list(CleanCityUserDetails user) {
		return addressRepository.findAllByUserIdAndMunicipalityIdOrderByCreatedAtDescIdAsc(
						user.getId(),
						user.getMunicipalityId()).stream()
				.map(AddressResponse::from)
				.toList();
	}

	@Transactional
	public AddressResponse create(CleanCityUserDetails user, AddressRequest request) {
		validateWard(user.getMunicipalityId(), request.wardId());
		Address address = new Address(
				UUID.randomUUID().toString(),
				user.getId(),
				user.getMunicipalityId(),
				request.wardId(),
				request.label().trim(),
				request.address().trim());
		return AddressResponse.from(addressRepository.save(address));
	}

	@Transactional
	public AddressResponse update(CleanCityUserDetails user, String id, AddressRequest request) {
		Address address = findOwnedAddress(user, id);
		validateWard(address.getMunicipalityId(), request.wardId());
		address.update(request.label().trim(), request.address().trim(), request.wardId());
		return AddressResponse.from(addressRepository.save(address));
	}

	@Transactional
	public void delete(CleanCityUserDetails user, String id) {
		addressRepository.delete(findOwnedAddress(user, id));
	}

	private Address findOwnedAddress(CleanCityUserDetails user, String id) {
		return addressRepository.findByIdAndUserIdAndMunicipalityId(
						id,
						user.getId(),
						user.getMunicipalityId())
				.orElseThrow(AddressNotFoundException::new);
	}

	private void validateWard(Long municipalityId, Long wardId) {
		if (municipalityId == null
				|| wardRepository.findByIdAndMunicipalityId(wardId, municipalityId).isEmpty()) {
			throw new InvalidAddressRequestException(
					"Select an available ward for your municipality.",
					"wardId");
		}
	}
}
