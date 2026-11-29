package com.cleancity.pickup.model;

public enum PickupStatus {
	PENDING,
	APPROVED,
	SCHEDULED,
	ASSIGNED,
	ON_THE_WAY,
	ARRIVED,
	COLLECTED,
	CANCELLED,
	FAILED;

	public boolean canBeChangedByCitizen() {
		return this == PENDING || this == APPROVED;
	}

	public boolean occupiesCapacity() {
		return this != COLLECTED && this != CANCELLED && this != FAILED;
	}
}
