package com.cleancity.complaint.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.cleancity.complaint.model.ComplaintUpvote;

public interface ComplaintUpvoteRepository extends JpaRepository<ComplaintUpvote, ComplaintUpvote.Ids> {}
