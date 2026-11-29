package com.cleancity.pickup.api;

import java.time.LocalDate;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.pickup.repository.PickupCollectionRepository;

@Service
public class WorkerCollectionService {

	private final PickupCollectionRepository collectionRepository;

	public WorkerCollectionService(PickupCollectionRepository collectionRepository) {
		this.collectionRepository = collectionRepository;
	}

	@Transactional(readOnly = true)
	public WorkerCollectionPageResponse list(
			CleanCityUserDetails worker,
			LocalDate date,
			int page,
			int size) {
		if (worker.getRole() != Role.WORKER || !worker.isActiveWorker()) {
			throw new ApiForbiddenException();
		}
		return WorkerCollectionPageResponse.from(collectionRepository.findWorkerCollections(
				worker.getId(),
				date,
				PageRequest.of(page, size)));
	}
}
