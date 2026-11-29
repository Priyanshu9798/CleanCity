package com.cleancity.identity.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.identity.model.PasswordResetToken;

import jakarta.persistence.LockModeType;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from PasswordResetToken t where t.tokenHash = :hash")
	Optional<PasswordResetToken> findByTokenHashForUpdate(@Param("hash") String hash);

	@Modifying
	@Query("update PasswordResetToken t set t.consumedAt = :now where t.user.id = :userId and t.consumedAt is null")
	void invalidateUnusedByUserId(@Param("userId") String userId, @Param("now") Instant now);
}
