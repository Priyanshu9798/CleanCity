package com.cleancity.municipality.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import com.cleancity.municipality.model.Ward;

public interface WardRepository extends JpaRepository<Ward, Long> {

	List<Ward> findAllByMunicipalityIdOrderByNameAscIdAsc(Long municipalityId);

	Optional<Ward> findByIdAndMunicipalityId(Long id, Long municipalityId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select ward from Ward ward where ward.id = :wardId")
	Optional<Ward> findForUpdateById(@Param("wardId") Long wardId);
}
