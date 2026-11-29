package com.cleancity.complaint.model;

import java.math.BigDecimal;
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
@Table(name = "complaints")
public class Complaint {
	@Id @Column(length=36, nullable=false, updatable=false) private String id;
	@Column(name="user_id", length=36, nullable=false, updatable=false) private String userId;
	@Column(name="municipality_id", nullable=false, updatable=false) private Long municipalityId;
	@Column(name="ward_id", nullable=false, updatable=false) private Long wardId;
	@Column(nullable=false,length=60) private String category;
	@Column(nullable=false,length=500) private String location;
	@Column(nullable=false,length=2000) private String description;
	@Column(nullable=false,length=16) private String severity;
	@Column(precision=9,scale=6) private BigDecimal latitude;
	@Column(precision=9,scale=6) private BigDecimal longitude;
	@Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private ComplaintStatus status;
	@Column(name="upvote_count",nullable=false) private int upvoteCount;
	@Column(name="reminder_count",nullable=false) private int reminderCount;
	@Column(name="reminder_at") private Instant reminderAt;
	@Column private Integer rating;
	@Column(name="rating_comment",length=500) private String ratingComment;
	@Column(name="resolved_at") private Instant resolvedAt;
	@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
	@Column(name="updated_at",nullable=false) private Instant updatedAt;
	protected Complaint() {}
	public Complaint(String id,String userId,Long municipalityId,Long wardId,String category,String location,String description,String severity,BigDecimal latitude,BigDecimal longitude) {
		this.id=id;this.userId=userId;this.municipalityId=municipalityId;this.wardId=wardId;this.category=category;this.location=location;this.description=description;this.severity=severity;this.latitude=latitude;this.longitude=longitude;this.status=ComplaintStatus.OPEN;this.upvoteCount=0;this.reminderCount=0;
	}
	@PrePersist void onCreate(){Instant now=Instant.now();createdAt=now;updatedAt=now;}
	@PreUpdate void onUpdate(){updatedAt=Instant.now();}
	public String getId(){return id;} public String getUserId(){return userId;} public Long getMunicipalityId(){return municipalityId;} public Long getWardId(){return wardId;} public String getCategory(){return category;} public String getLocation(){return location;} public String getDescription(){return description;} public String getSeverity(){return severity;} public BigDecimal getLatitude(){return latitude;} public BigDecimal getLongitude(){return longitude;} public ComplaintStatus getStatus(){return status;} public int getUpvoteCount(){return upvoteCount;} public int getReminderCount(){return reminderCount;} public Instant getReminderAt(){return reminderAt;} public Integer getRating(){return rating;} public String getRatingComment(){return ratingComment;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
	public void addUpvote(){upvoteCount++;}
	public void reopen(){if(status!=ComplaintStatus.RESOLVED) throw new IllegalStateException("Only resolved complaints can be reopened.");status=ComplaintStatus.OPEN;resolvedAt=null;}
	public void remind(Instant now){if(status==ComplaintStatus.RESOLVED) throw new IllegalStateException("Resolved complaints cannot be reminded.");if(reminderAt!=null&&reminderAt.plusSeconds(3600).isAfter(now)) throw new IllegalStateException("Reminder is limited to once per hour.");reminderCount++;reminderAt=now;}
	public void rate(int stars,String comment){if(status!=ComplaintStatus.RESOLVED)throw new IllegalStateException("Only resolved complaints can be rated.");if(rating!=null)throw new IllegalStateException("Complaint is already rated.");if(stars<1||stars>5)throw new IllegalArgumentException("Rating must be from 1 to 5.");rating=stars;ratingComment=comment;}
}
