package com.cleancity.pickup.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.cleancity.pickup.model.CollectionSegregation;

public interface WorkerCollectionProjection {

	String getPickupId();

	LocalDate getCollectionDate();

	String getCategory();

	BigDecimal getWeightKg();

	CollectionSegregation getSegregationStatus();

	Instant getCollectedAt();
}
