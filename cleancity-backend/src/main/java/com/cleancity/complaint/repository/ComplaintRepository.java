package com.cleancity.complaint.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.complaint.model.Complaint;

public interface ComplaintRepository extends JpaRepository<Complaint, String> {
	List<Complaint> findByUserIdAndMunicipalityIdOrderByCreatedAtDesc(String userId, Long municipalityId);
	List<Complaint> findByMunicipalityIdOrderByCreatedAtDesc(Long municipalityId);
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Complaint c where c.id=:id")
	Optional<Complaint> findForUpdateById(@Param("id") String id);
}
