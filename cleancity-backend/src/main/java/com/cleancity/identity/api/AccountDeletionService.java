package com.cleancity.identity.api;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.identity.model.AccountDeletionRequest;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.AccountDeletionRequestRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;

@Service
public class AccountDeletionService {
	private final AccountDeletionRequestRepository deletionRequestRepository;
	private final UserAccountRepository userAccountRepository;

	public AccountDeletionService(
			AccountDeletionRequestRepository deletionRequestRepository,
			UserAccountRepository userAccountRepository) {
		this.deletionRequestRepository = deletionRequestRepository;
		this.userAccountRepository = userAccountRepository;
	}

	@Transactional
	public void requestDeletion(CleanCityUserDetails user, DeleteAccountRequest request) {
		UserAccount account = userAccountRepository.findForUpdateById(user.getId())
				.orElseThrow(() -> new IllegalStateException("Authenticated user account not found."));
		if (deletionRequestRepository
				.findFirstByUserIdAndStatusOrderByRequestedAtDesc(account.getId(), "PENDING")
				.isPresent()) {
			return;
		}
		String reason = request.reason() == null ? null : request.reason().trim();
		deletionRequestRepository.save(new AccountDeletionRequest(
				UUID.randomUUID().toString(),
				account,
				reason.isEmpty() ? null : reason,
				Instant.now()));
	}
}
