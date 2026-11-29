package com.cleancity.pickup.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cleancity.pickup.model.PickupStatusEvent;

public interface PickupStatusEventRepository extends JpaRepository<PickupStatusEvent, String> {

	List<PickupStatusEvent> findAllByPickupRequestIdOrderByCreatedAtAscIdAsc(String pickupRequestId);
}
