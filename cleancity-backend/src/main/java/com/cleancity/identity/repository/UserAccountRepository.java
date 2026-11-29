package com.cleancity.identity.repository;

import java.util.Optional;
import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {

	Optional<UserAccount> findByEmailNormalized(String emailNormalized);

	boolean existsByEmailNormalized(String emailNormalized);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select account from UserAccount account where account.id = :id")
	Optional<UserAccount> findForUpdateById(@Param("id") String id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select account from UserAccount account
			where account.id = :workerId
				and account.role = :role
				and account.accountStatus = :status
				and account.emailVerified = true
				and account.municipalityId = :municipalityId
				and account.wardId = :wardId
			""")
	Optional<UserAccount> findActiveWorkerForAssignment(
			@Param("workerId") String workerId,
			@Param("role") Role role,
			@Param("status") AccountStatus status,
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId);

	@Query("""
			select account from UserAccount account
			where account.role = :role
				and account.accountStatus = :status
				and account.emailVerified = true
				and account.wardId is not null
				and (:municipalityId is null or account.municipalityId = :municipalityId)
				and (:wardId is null or account.wardId = :wardId)
			order by account.displayName asc, account.id asc
			""")
	Page<UserAccount> findActiveWorkers(
			@Param("role") Role role,
			@Param("status") AccountStatus status,
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			Pageable pageable);

	@Query("""
			select account from UserAccount account
			where account.role in :roles
				and (:municipalityId is null or account.municipalityId = :municipalityId)
				and (:wardId is null or account.wardId = :wardId)
				and (:roleFilter is null or account.role = :roleFilter)
			order by account.displayName asc, account.id asc
			""")
	Page<UserAccount> findAdminUsers(
			@Param("roles") List<Role> roles,
			@Param("municipalityId") Long municipalityId,
			@Param("wardId") Long wardId,
			@Param("roleFilter") Role roleFilter,
			Pageable pageable);
}
