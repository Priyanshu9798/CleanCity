package com.cleancity.identity.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleancity.identity.model.Municipality;

public interface MunicipalityRepository extends JpaRepository<Municipality, Long> {

	List<Municipality> findAllByOrderByNameAscIdAsc();
}
