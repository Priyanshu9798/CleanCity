package com.cleancity.complaint.model;

import java.io.Serializable;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name="complaint_upvotes")
public class ComplaintUpvote {
	@EmbeddedId private Ids id;
	@Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
	protected ComplaintUpvote(){}
	public ComplaintUpvote(String complaintId,String userId){this.id=new Ids(complaintId,userId);}
	@PrePersist void onCreate(){createdAt=Instant.now();}
	@Embeddable public static class Ids implements Serializable {
		@Column(name="complaint_id",length=36) private String complaintId;
		@Column(name="user_id",length=36) private String userId;
		protected Ids(){}
		public Ids(String complaintId,String userId){this.complaintId=complaintId;this.userId=userId;}
		public String getComplaintId(){return complaintId;} public String getUserId(){return userId;}
		public boolean equals(Object o){if(this==o)return true;if(!(o instanceof Ids other))return false;return complaintId.equals(other.complaintId)&&userId.equals(other.userId);}
		public int hashCode(){return 31*complaintId.hashCode()+userId.hashCode();}
	}
}
