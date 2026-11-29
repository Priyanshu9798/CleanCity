package com.cleancity.pickup.api;

import java.time.LocalDate;

import com.cleancity.pickup.model.PickupStatus;
import com.cleancity.scheduling.model.PickupSlot;

public interface PickupDispatchProjection {

	String getId();

	String getCitizenId();

	String getCitizenName();

	String getAddressId();

	String getAddressLabel();

	String getAddressLine();

	Long getMunicipalityId();

	Long getWardId();

	String getCategory();

	LocalDate getDate();

	PickupSlot getSlot();

	PickupStatus getStatus();

	String getNotes();

	String getAssignedWorkerId();
}
