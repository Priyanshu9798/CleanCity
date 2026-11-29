package com.cleancity.identity.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.identity.model.EmailVerificationToken;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select token
			from EmailVerificationToken token
			join fetch token.user
			where token.tokenHash = :tokenHash
			""")
	Optional<EmailVerificationToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

	@Modifying
	@Query("""
			update EmailVerificationToken token
			set token.consumedAt = :consumedAt
			where token.user.id = :userId
				and token.consumedAt is null
			""")
	int invalidateUnusedByUserId(
			@Param("userId") String userId,
			@Param("consumedAt") java.time.Instant consumedAt);
}
