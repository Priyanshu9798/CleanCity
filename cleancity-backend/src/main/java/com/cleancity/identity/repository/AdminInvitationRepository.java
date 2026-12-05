package com.cleancity.identity.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cleancity.identity.model.AdminInvitation;

public interface AdminInvitationRepository extends JpaRepository<AdminInvitation, Long> {

	// Lock only the invitation row; joined FOR UPDATE aliases are incompatible with TiDB.
	@Query(value = """
			select * from admin_invitations
			where token_hash = :tokenHash
			for update
			""", nativeQuery = true)
	Optional<AdminInvitation> findForUpdateByTokenHash(@Param("tokenHash") String tokenHash);

	@Modifying
	@Query("""
			update AdminInvitation invitation
			set invitation.consumedAt = :consumedAt
			where invitation.user.id = :userId
				and invitation.consumedAt is null
			""")
	int invalidateUnusedByUserId(
			@Param("userId") String userId,
			@Param("consumedAt") Instant consumedAt);
}
