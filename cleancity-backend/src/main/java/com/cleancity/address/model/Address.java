package com.cleancity.address.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "addresses")
public class Address {

	@Id
	@Column(length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "user_id", length = 36, nullable = false, updatable = false)
	private String userId;

	@Column(name = "municipality_id", nullable = false, updatable = false)
	private Long municipalityId;

	@Column(name = "ward_id", nullable = false)
	private Long wardId;

	@Column(nullable = false, length = 80)
	private String label;

	@Column(name = "address_line", nullable = false, length = 500)
	private String addressLine;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Address() {
	}

	public Address(
			String id,
			String userId,
			Long municipalityId,
			Long wardId,
			String label,
			String addressLine) {
		this.id = id;
		this.userId = userId;
		this.municipalityId = municipalityId;
		this.wardId = wardId;
		this.label = label;
		this.addressLine = addressLine;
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

	public String getUserId() {
		return userId;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public String getLabel() {
		return label;
	}

	public String getAddressLine() {
		return addressLine;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void update(String label, String addressLine, Long wardId) {
		this.label = label;
		this.addressLine = addressLine;
		this.wardId = wardId;
	}
}
