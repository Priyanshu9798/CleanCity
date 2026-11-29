package com.cleancity.identity.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "cc_users")
public class UserAccount {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(nullable = false, length = 254)
	private String email;

	@Column(name = "email_normalized", nullable = false, unique = true, length = 254)
	private String emailNormalized;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "display_name", nullable = false, length = 120)
	private String displayName;

	@Column(name = "phone_number", length = 10)
	private String phoneNumber;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private Role role;

	@Enumerated(EnumType.STRING)
	@Column(name = "account_status", nullable = false, length = 32)
	private AccountStatus accountStatus;

	@Column(name = "email_verified", nullable = false)
	private boolean emailVerified;

	@Column(name = "municipality_id")
	private Long municipalityId;

	@Column(name = "ward_id")
	private Long wardId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected UserAccount() {
	}

	public UserAccount(
			String id,
			String email,
			String emailNormalized,
			String passwordHash,
			String displayName,
			Role role,
			AccountStatus accountStatus,
			boolean emailVerified,
			Long municipalityId,
			Long wardId) {
		this(
				id,
				email,
				emailNormalized,
				passwordHash,
				displayName,
				role,
				accountStatus,
				emailVerified,
				municipalityId,
				wardId,
				null);
	}

	public UserAccount(
			String id,
			String email,
			String emailNormalized,
			String passwordHash,
			String displayName,
			Role role,
			AccountStatus accountStatus,
			boolean emailVerified,
			Long municipalityId,
			Long wardId,
			String phoneNumber) {
		this.id = id;
		this.email = email;
		this.emailNormalized = emailNormalized;
		this.passwordHash = passwordHash;
		this.displayName = displayName;
		this.phoneNumber = phoneNumber;
		this.role = role;
		this.accountStatus = accountStatus;
		this.emailVerified = emailVerified;
		this.municipalityId = municipalityId;
		this.wardId = wardId;
	}

	@PrePersist
	void initializeTimestamps() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void updateTimestamp() {
		updatedAt = Instant.now();
	}

	public String getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getEmailNormalized() {
		return emailNormalized;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public Role getRole() {
		return role;
	}

	public AccountStatus getAccountStatus() {
		return accountStatus;
	}

	public boolean isEmailVerified() {
		return emailVerified;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void verifyEmail() {
		if (role != Role.CITIZEN && role != Role.WORKER) {
			throw new IllegalStateException("This account type cannot be verified through public registration.");
		}
		emailVerified = true;
		accountStatus = role == Role.CITIZEN ? AccountStatus.ACTIVE : AccountStatus.PENDING_APPROVAL;
	}

	public void updateProfile(String displayName, String phoneNumber) {
		this.displayName = displayName;
		this.phoneNumber = phoneNumber;
	}

	public void updatePasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public void approveWorkerApplication() {
		if (role != Role.WORKER || !emailVerified || accountStatus != AccountStatus.PENDING_APPROVAL) {
			throw new IllegalStateException("Only a verified pending worker can be approved.");
		}
		accountStatus = AccountStatus.ACTIVE;
	}

	public void acceptAdminInvitation(String passwordHash) {
		if ((role != Role.CITY_ADMIN && role != Role.WARD_OFFICER)
				|| emailVerified
				|| accountStatus != AccountStatus.PENDING_VERIFICATION) {
			throw new IllegalStateException("Only a pending invited administrator can accept an invitation.");
		}
		this.passwordHash = passwordHash;
		emailVerified = true;
		accountStatus = AccountStatus.ACTIVE;
	}
}
