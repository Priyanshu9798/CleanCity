package com.cleancity.identity.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.identity.model.EmailVerificationToken;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {

	// Use native TiDB/MySQL row locking to avoid Hibernate-generated FOR UPDATE OF aliases.
	@Query(value = """
			select * from email_verification_tokens
			where token_hash = :tokenHash
			for update
			""", nativeQuery = true)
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
