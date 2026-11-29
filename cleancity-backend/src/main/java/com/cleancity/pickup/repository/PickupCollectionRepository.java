package com.cleancity.pickup.repository;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.pickup.api.WorkerCollectionProjection;
import com.cleancity.pickup.model.PickupCollection;

public interface PickupCollectionRepository extends JpaRepository<PickupCollection, String> {

	@Query("""
			select request.id as pickupId,
				request.collectionDate as collectionDate,
				request.category as category,
				collection.weightKg as weightKg,
				collection.segregationStatus as segregationStatus,
				collection.collectedAt as collectedAt
			from PickupCollection collection
			join PickupRequest request on request.id = collection.pickupRequestId
			where collection.workerId = :workerId
				and (:date is null or request.collectionDate = :date)
			order by collection.collectedAt desc, request.id asc
			""")
	Page<WorkerCollectionProjection> findWorkerCollections(
			@Param("workerId") String workerId,
			@Param("date") LocalDate date,
			Pageable pageable);
}
