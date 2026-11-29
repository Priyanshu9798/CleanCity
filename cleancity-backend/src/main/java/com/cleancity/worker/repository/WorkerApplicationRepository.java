package com.cleancity.worker.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationStatus;

public interface WorkerApplicationRepository extends JpaRepository<WorkerApplication, String> {

	Optional<WorkerApplication> findByUser_Id(String userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select application
			from WorkerApplication application
			join fetch application.user
			where application.user.id = :userId
			""")
	Optional<WorkerApplication> findForUpdateByUserId(@Param("userId") String userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select application
			from WorkerApplication application
			join fetch application.user
			where application.id = :id
			""")
	Optional<WorkerApplication> findForUpdateById(@Param("id") String id);

	@EntityGraph(attributePaths = "user")
	@Query("""
			select application
			from WorkerApplication application
			where application.status <> :pendingVerification
				and (:municipalityId is null or application.municipalityId = :municipalityId)
				and (:wardId is null or application.wardId = :wardId)
				and (:status is null or application.status = :status)
			""")
	Page<WorkerApplication> findForReview(
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			@Param("status") WorkerApplicationStatus status,
			@Param("pendingVerification") WorkerApplicationStatus pendingVerification,
			Pageable pageable);
}
