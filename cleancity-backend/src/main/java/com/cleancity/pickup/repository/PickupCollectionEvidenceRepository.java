package com.cleancity.pickup.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleancity.pickup.model.PickupCollectionEvidence;

public interface PickupCollectionEvidenceRepository extends JpaRepository<PickupCollectionEvidence, String> {

	List<PickupCollectionEvidence> findAllByPickupRequestIdOrderByEvidenceTypeAscCreatedAtAsc(
			String pickupRequestId);

	Optional<PickupCollectionEvidence> findByIdAndPickupRequestId(String id, String pickupRequestId);
}
