package com.cleancity.scheduling.model;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum PickupSlot {
	MORNING("Morning"),
	AFTERNOON("Afternoon"),
	EVENING("Evening");

	private final String label;

	PickupSlot(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	public static List<PickupSlot> orderedValues() {
		return List.of(values());
	}

	public static Optional<PickupSlot> fromCode(String code) {
		return Arrays.stream(values())
				.filter(slot -> slot.name().equals(code))
				.findFirst();
	}
}
