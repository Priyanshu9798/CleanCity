package com.cleancity.scheduling.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.scheduling.model.SlotCapacity;
import com.cleancity.scheduling.model.SlotCapacityId;

public interface SlotCapacityRepository extends JpaRepository<SlotCapacity, SlotCapacityId> {

	List<SlotCapacity> findAllByMunicipalityIdAndWardIdAndCollectionDate(
			Long municipalityId,
			Long wardId,
			LocalDate collectionDate);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select capacity from SlotCapacity capacity
			where capacity.municipalityId = :municipalityId
				and capacity.wardId = :wardId
				and capacity.collectionDate = :collectionDate
				and capacity.slot = :slot
			""")
	Optional<SlotCapacity> findForUpdate(
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			@Param("collectionDate") LocalDate collectionDate,
			@Param("slot") PickupSlot slot);

	@Modifying
	@Query(value = """
			UPDATE slot_capacities
			SET reserved_count = reserved_count + 1
			WHERE municipality_id = :municipalityId
				AND ward_id = :wardId
				AND collection_date = :collectionDate
				AND slot_code = :slotCode
				AND reserved_count < max_capacity
			""", nativeQuery = true)
	int reserveIfAvailable(
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			@Param("collectionDate") LocalDate collectionDate,
			@Param("slotCode") String slotCode);

	@Modifying
	@Query(value = """
			UPDATE slot_capacities
			SET reserved_count = reserved_count - 1
			WHERE municipality_id = :municipalityId
				AND ward_id = :wardId
				AND collection_date = :collectionDate
				AND slot_code = :slotCode
				AND reserved_count > 0
			""", nativeQuery = true)
	int releaseIfReserved(
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			@Param("collectionDate") LocalDate collectionDate,
			@Param("slotCode") String slotCode);
}
