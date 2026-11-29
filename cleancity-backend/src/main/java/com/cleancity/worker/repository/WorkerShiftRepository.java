package com.cleancity.worker.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.worker.model.WorkerShift;

public interface WorkerShiftRepository extends JpaRepository<WorkerShift, String> {

	boolean existsByWorkerIdAndEndedAtIsNull(String workerId);

	Optional<WorkerShift> findFirstByWorkerIdAndEndedAtIsNullOrderByStartedAtDesc(String workerId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select shift from WorkerShift shift
			where shift.workerId = :workerId and shift.endedAt is null
			""")
	Optional<WorkerShift> findActiveForUpdate(@Param("workerId") String workerId);
}
