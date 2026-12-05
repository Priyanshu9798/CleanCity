package com.cleancity.worker.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationStatus;

public interface WorkerApplicationRepository extends JpaRepository<WorkerApplication, String> {

	Optional<WorkerApplication> findByUser_Id(String userId);

	// Lock the worker application row without a joined-table FOR UPDATE alias.
	@Query(value = """
			select * from worker_applications
			where user_id = :userId
			for update
			""", nativeQuery = true)
	Optional<WorkerApplication> findForUpdateByUserId(@Param("userId") String userId);

	@Query(value = """
			select * from worker_applications
			where id = :id
			for update
			""", nativeQuery = true)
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
