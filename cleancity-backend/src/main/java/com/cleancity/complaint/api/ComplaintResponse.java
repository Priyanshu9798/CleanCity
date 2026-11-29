package com.cleancity.complaint.api;

import java.math.BigDecimal;
import java.time.Instant;

import com.cleancity.complaint.model.Complaint;

public record ComplaintResponse(
	String id,String category,String location,String description,String severity,
	BigDecimal latitude,BigDecimal longitude,String status,int upvoteCount,
	int reminderCount,Integer rating,String ratingComment,Instant createdAt,Instant updatedAt) {
	public static ComplaintResponse from(Complaint c){
		return new ComplaintResponse(c.getId(),c.getCategory(),c.getLocation(),c.getDescription(),c.getSeverity(),c.getLatitude(),c.getLongitude(),c.getStatus().name(),c.getUpvoteCount(),c.getReminderCount(),c.getRating(),c.getRatingComment(),c.getCreatedAt(),c.getUpdatedAt());
	}
}
