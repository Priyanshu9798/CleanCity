package com.cleancity.identity.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.cleancity.identity.model.AccountDeletionRequest;

public interface AccountDeletionRequestRepository extends JpaRepository<AccountDeletionRequest, String> {
	Optional<AccountDeletionRequest> findFirstByUserIdAndStatusOrderByRequestedAtDesc(String userId, String status);
}
