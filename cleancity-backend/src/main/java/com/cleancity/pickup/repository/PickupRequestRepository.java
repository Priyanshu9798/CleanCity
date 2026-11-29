package com.cleancity.pickup.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import com.cleancity.pickup.model.PickupRequest;
import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.pickup.api.PickupDispatchProjection;

public interface PickupRequestRepository extends JpaRepository<PickupRequest, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select request
			from PickupRequest request
			where request.id = :id
				and (:municipalityId is null or request.municipalityId = :municipalityId)
				and (:wardId is null or request.wardId = :wardId)
			""")
	Optional<PickupRequest> findForManagerUpdate(
			@Param("id") String id,
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId);

	@Query("""
			select request.id as id,
				request.userId as citizenId,
				citizen.displayName as citizenName,
				address.id as addressId,
				address.label as addressLabel,
				address.addressLine as addressLine,
				request.municipalityId as municipalityId,
				request.wardId as wardId,
				request.category as category,
				request.collectionDate as date,
				request.slot as slot,
				request.status as status,
				request.notes as notes,
				request.assignedWorkerId as assignedWorkerId
			from PickupRequest request
			join request.citizen citizen
			join request.address address
			where (:municipalityId is null or request.municipalityId = :municipalityId)
				and (:wardId is null or request.wardId = :wardId)
				and (:date is null or request.collectionDate = :date)
				and (:status is null or request.status = :status)
			order by request.collectionDate asc, request.createdAt asc, request.id asc
			""")
	Page<PickupDispatchProjection> findForManager(
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			@Param("date") LocalDate date,
			@Param("status") PickupStatus status,
			Pageable pageable);

	@Query("""
			select request.id as id,
				request.userId as citizenId,
				citizen.displayName as citizenName,
				address.id as addressId,
				address.label as addressLabel,
				address.addressLine as addressLine,
				request.municipalityId as municipalityId,
				request.wardId as wardId,
				request.category as category,
				request.collectionDate as date,
				request.slot as slot,
				request.status as status,
				request.notes as notes,
				request.assignedWorkerId as assignedWorkerId
			from PickupRequest request
			join request.citizen citizen
			join request.address address
			where request.assignedWorkerId = :workerId
				and request.collectionDate = :date
				and request.status in :statuses
			order by request.collectionDate asc, request.slot asc, request.id asc
			""")
	Page<PickupDispatchProjection> findTasksForWorker(
			@Param("workerId") String workerId,
			@Param("date") LocalDate date,
			@Param("statuses") List<PickupStatus> statuses,
			Pageable pageable);

	@Query("""
			select request.id as id,
				request.userId as citizenId,
				citizen.displayName as citizenName,
				address.id as addressId,
				address.label as addressLabel,
				address.addressLine as addressLine,
				request.municipalityId as municipalityId,
				request.wardId as wardId,
				request.category as category,
				request.collectionDate as date,
				request.slot as slot,
				request.status as status,
				request.notes as notes,
				request.assignedWorkerId as assignedWorkerId
			from PickupRequest request
			join request.citizen citizen
			join request.address address
			where request.id = :id
			""")
	Optional<PickupDispatchProjection> findDispatchProjectionById(@Param("id") String id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select request from PickupRequest request
			where request.id = :id
				and request.assignedWorkerId = :workerId
			""")
	Optional<PickupRequest> findForWorkerUpdate(
			@Param("id") String id,
			@Param("workerId") String workerId);

	Optional<PickupRequest> findByIdAndAssignedWorkerId(String id, String assignedWorkerId);

	long countByAssignedWorkerIdAndStatusIn(String assignedWorkerId, List<PickupStatus> statuses);

	Optional<PickupRequest> findByIdAndUserIdAndMunicipalityId(String id, String userId, Long municipalityId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select request from PickupRequest request
			where request.id = :id
				and request.userId = :userId
				and request.municipalityId = :municipalityId
			""")
	Optional<PickupRequest> findForUpdateByIdAndUserIdAndMunicipalityId(
			@Param("id") String id,
			@Param("userId") String userId,
			@Param("municipalityId") Long municipalityId);

	Optional<PickupRequest> findByUserIdAndIdempotencyKey(String userId, String idempotencyKey);

	boolean existsByUserIdAndAddressIdAndCollectionDateAndStatusNotInAndIdNot(
			String userId,
			String addressId,
			LocalDate collectionDate,
			List<PickupStatus> excludedStatuses,
			String excludedId);

	boolean existsByUserIdAndAddressIdAndCollectionDateAndStatusNotIn(
			String userId,
			String addressId,
			LocalDate collectionDate,
			List<PickupStatus> excludedStatuses);

	Page<PickupRequest> findAllByUserIdAndMunicipalityIdOrderByCreatedAtDescIdAsc(
			String userId,
			Long municipalityId,
			Pageable pageable);

	Page<PickupRequest> findAllByUserIdAndMunicipalityIdAndStatusOrderByCreatedAtDescIdAsc(
			String userId,
			Long municipalityId,
			PickupStatus status,
			Pageable pageable);
}
