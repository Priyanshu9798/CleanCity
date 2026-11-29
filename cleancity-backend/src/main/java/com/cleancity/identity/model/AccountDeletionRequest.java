package com.cleancity.identity.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_deletion_requests")
public class AccountDeletionRequest {
	@Id
	@Column(length = 36, nullable = false)
	private String id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserAccount user;

	@Column(length = 500)
	private String reason;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "requested_at", nullable = false)
	private Instant requestedAt;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	protected AccountDeletionRequest() {}

	public AccountDeletionRequest(String id, UserAccount user, String reason, Instant requestedAt) {
		this.id = id;
		this.user = user;
		this.reason = reason;
		this.status = "PENDING";
		this.requestedAt = requestedAt;
	}
}
