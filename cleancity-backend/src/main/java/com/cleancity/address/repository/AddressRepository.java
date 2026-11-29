package com.cleancity.address.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleancity.address.model.Address;

public interface AddressRepository extends JpaRepository<Address, String> {

	List<Address> findAllByUserIdAndMunicipalityIdOrderByCreatedAtDescIdAsc(
			String userId,
			Long municipalityId);

	Optional<Address> findByIdAndUserIdAndMunicipalityId(
			String id,
			String userId,
			Long municipalityId);

	Optional<Address> findByIdAndUserIdAndMunicipalityIdAndWardId(
			String id,
			String userId,
			Long municipalityId,
			Long wardId);
}
