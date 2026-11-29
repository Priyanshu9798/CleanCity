package com.cleancity.worker.api;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationEvent;
import com.cleancity.worker.model.WorkerApplicationStatus;
import com.cleancity.worker.repository.WorkerApplicationEventRepository;
import com.cleancity.worker.repository.WorkerApplicationRepository;

@Service
public class WorkerApplicationService {

	private final WorkerApplicationRepository applicationRepository;
	private final WorkerApplicationEventRepository eventRepository;

	public WorkerApplicationService(
			WorkerApplicationRepository applicationRepository,
			WorkerApplicationEventRepository eventRepository) {
		this.applicationRepository = applicationRepository;
		this.eventRepository = eventRepository;
	}

	@Transactional(readOnly = true)
	public WorkerApplicationResponse getMyApplication(CleanCityUserDetails user) {
		requireWorker(user);
		WorkerApplication application = applicationRepository.findByUser_Id(user.getId())
				.orElseThrow(() -> new ApiNotFoundException(
						"WORKER_APPLICATION_NOT_FOUND",
						"Worker application not found."));
		return WorkerApplicationResponse.from(application);
	}

	@Transactional
	public WorkerApplicationResponse resubmit(
			CleanCityUserDetails user,
			SubmitWorkerApplicationRequest request) {
		requireWorker(user);
		WorkerApplication application = applicationRepository.findForUpdateByUserId(user.getId())
				.orElseThrow(() -> new ApiNotFoundException(
						"WORKER_APPLICATION_NOT_FOUND",
						"Worker application not found."));
		if (application.getStatus() != WorkerApplicationStatus.NEEDS_INFO) {
			throw new ApiConflictException(
					"APPLICATION_NOT_AWAITING_INFORMATION",
					"Application details can only be updated when more information has been requested.");
		}

		String reference = request.reference().trim();
		if (reference.isEmpty()) {
			throw new ApiFieldValidationException("reference", "Provide the requested application information.");
		}
		WorkerApplicationStatus previousStatus = application.resubmit(reference);
		recordEvent(application, user.getId(), "RESUBMITTED", previousStatus, application.getStatus(), null);
		return WorkerApplicationResponse.from(application);
	}

	@Transactional(readOnly = true)
	public WorkerApplicationPageResponse listForReview(
			CleanCityUserDetails manager,
			String status,
			int page,
			int size) {
		ManagerScope scope = managerScope(manager);
		WorkerApplicationStatus filter = parseStatus(status);
		Pageable pageable = PageRequest.of(
				page,
				size,
				Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id")));
		Page<WorkerApplication> applications = applicationRepository.findForReview(
				scope.municipalityId(),
				scope.wardId(),
				filter,
				WorkerApplicationStatus.PENDING_VERIFICATION,
				pageable);
		return WorkerApplicationPageResponse.from(applications);
	}

	@Transactional
	public WorkerApplicationResponse approve(
			CleanCityUserDetails manager,
			String applicationId,
			ReviewWorkerApplicationRequest request) {
		return review(manager, applicationId, request, WorkerApplicationStatus.ACTIVE, "APPROVED", false);
	}

	@Transactional
	public WorkerApplicationResponse reject(
			CleanCityUserDetails manager,
			String applicationId,
			ReviewWorkerApplicationRequest request) {
		return review(manager, applicationId, request, WorkerApplicationStatus.REJECTED, "REJECTED", true);
	}

	@Transactional
	public WorkerApplicationResponse requestInformation(
			CleanCityUserDetails manager,
			String applicationId,
			ReviewWorkerApplicationRequest request) {
		return review(manager, applicationId, request, WorkerApplicationStatus.NEEDS_INFO, "INFORMATION_REQUESTED", true);
	}

	private WorkerApplicationResponse review(
			CleanCityUserDetails manager,
			String applicationId,
			ReviewWorkerApplicationRequest request,
			WorkerApplicationStatus newStatus,
			String eventType,
			boolean reasonRequired) {
		managerScope(manager);
		WorkerApplication application = applicationRepository.findForUpdateById(applicationId)
				.orElseThrow(() -> new ApiNotFoundException(
						"WORKER_APPLICATION_NOT_FOUND",
						"Worker application not found."));
		ensureManagerScope(manager, application);
		if (application.getStatus() != WorkerApplicationStatus.PENDING) {
			throw new ApiConflictException(
					"APPLICATION_NOT_REVIEWABLE",
					"Only pending applications can be reviewed.");
		}

		String reason = request == null || request.reason() == null ? "" : request.reason().trim();
		if (reasonRequired && reason.isEmpty()) {
			throw new ApiFieldValidationException("reason", "Provide a reason for this decision.");
		}
		if (newStatus == WorkerApplicationStatus.ACTIVE) {
			if (!application.getUser().isEmailVerified()
					|| application.getUser().getAccountStatus() != AccountStatus.PENDING_APPROVAL) {
				throw new ApiConflictException(
						"APPLICATION_NOT_READY",
						"Only email-verified worker applications can be approved.");
			}
			application.getUser().approveWorkerApplication();
		}

		WorkerApplicationStatus previousStatus = application.review(
				newStatus,
				reason.isEmpty() ? null : reason,
				manager.getId(),
				Instant.now());
		recordEvent(
				application,
				manager.getId(),
				eventType,
				previousStatus,
				newStatus,
				reason.isEmpty() ? null : reason);
		return WorkerApplicationResponse.from(application);
	}

	private WorkerApplicationStatus parseStatus(String status) {
		if (status == null || status.isBlank() || status.trim().equalsIgnoreCase("ALL")) {
			return null;
		}
		try {
			return WorkerApplicationStatus.valueOf(status.trim().toUpperCase());
		} catch (IllegalArgumentException exception) {
			throw new ApiFieldValidationException("status", "Choose a valid worker application status.");
		}
	}

	private ManagerScope managerScope(CleanCityUserDetails manager) {
		return switch (manager.getRole()) {
			case SUPER_ADMIN -> new ManagerScope(null, null);
			case CITY_ADMIN -> {
				if (manager.getMunicipalityId() == null) {
					throw new ApiForbiddenException();
				}
				yield new ManagerScope(manager.getMunicipalityId(), null);
			}
			case WARD_OFFICER -> {
				if (manager.getMunicipalityId() == null || manager.getWardId() == null) {
					throw new ApiForbiddenException();
				}
				yield new ManagerScope(manager.getMunicipalityId(), manager.getWardId());
			}
			default -> throw new ApiForbiddenException();
		};
	}

	private void ensureManagerScope(CleanCityUserDetails manager, WorkerApplication application) {
		ManagerScope scope = managerScope(manager);
		if ((scope.municipalityId() != null
						&& !scope.municipalityId().equals(application.getMunicipalityId()))
				|| (scope.wardId() != null && !scope.wardId().equals(application.getWardId()))) {
			throw new ApiForbiddenException();
		}
	}

	private void requireWorker(CleanCityUserDetails user) {
		if (user.getRole() != Role.WORKER) {
			throw new ApiForbiddenException();
		}
	}

	private void recordEvent(
			WorkerApplication application,
			String actorUserId,
			String eventType,
			WorkerApplicationStatus previousStatus,
			WorkerApplicationStatus newStatus,
			String reason) {
		eventRepository.save(new WorkerApplicationEvent(
				UUID.randomUUID().toString(),
				application.getId(),
				actorUserId,
				eventType,
				previousStatus,
				newStatus,
				reason));
	}

	private record ManagerScope(Long municipalityId, Long wardId) {
	}
}
