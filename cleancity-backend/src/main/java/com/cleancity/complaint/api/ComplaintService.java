package com.cleancity.complaint.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.complaint.model.Complaint;
import com.cleancity.complaint.model.ComplaintUpvote;
import com.cleancity.complaint.repository.ComplaintRepository;
import com.cleancity.complaint.repository.ComplaintUpvoteRepository;
import com.cleancity.identity.security.CleanCityUserDetails;

@Service
public class ComplaintService {
	private final ComplaintRepository complaintRepository;
	private final ComplaintUpvoteRepository upvoteRepository;

	public ComplaintService(ComplaintRepository complaintRepository,ComplaintUpvoteRepository upvoteRepository){this.complaintRepository=complaintRepository;this.upvoteRepository=upvoteRepository;}

	@Transactional
	public ComplaintResponse create(CleanCityUserDetails user,CreateComplaintRequest request){
		if(user.getMunicipalityId()==null||user.getWardId()==null) throw new ApiConflictException("COMPLAINT_SCOPE_REQUIRED","Municipality and ward assignment are required.");
		String severity=request.severity().trim().toUpperCase();
		if(!List.of("LOW","MEDIUM","HIGH","CRITICAL").contains(severity)) throw new ApiConflictException("INVALID_SEVERITY","Severity must be LOW, MEDIUM, HIGH or CRITICAL.");
		Complaint complaint=new Complaint(UUID.randomUUID().toString(),user.getId(),user.getMunicipalityId(),user.getWardId(),request.category().trim(),request.location().trim(),request.description().trim(),severity,request.latitude(),request.longitude());
		return ComplaintResponse.from(complaintRepository.save(complaint));
	}
	@Transactional(readOnly=true)
	public List<ComplaintResponse> mine(CleanCityUserDetails user){
		return complaintRepository.findByUserIdAndMunicipalityIdOrderByCreatedAtDesc(user.getId(),user.getMunicipalityId()).stream().map(ComplaintResponse::from).toList();
	}
	@Transactional(readOnly=true)
	public ComplaintResponse get(CleanCityUserDetails user,String id){
		Complaint c=findOwned(user,id);
		return ComplaintResponse.from(c);
	}
	@Transactional(readOnly=true)
	public List<ComplaintResponse> nearby(CleanCityUserDetails user,BigDecimal lat,BigDecimal lng,String category){
		if(user.getMunicipalityId()==null) return List.of();
		return complaintRepository.findByMunicipalityIdOrderByCreatedAtDesc(user.getMunicipalityId()).stream()
			.filter(c->lat==null||lng==null||c.getLatitude()==null||c.getLongitude()==null||distanceKm(lat.doubleValue(),lng.doubleValue(),c.getLatitude().doubleValue(),c.getLongitude().doubleValue())<=0.05)
			.filter(c->category==null||category.isBlank()||c.getCategory().equalsIgnoreCase(category.trim()))
			.map(ComplaintResponse::from).toList();
	}
	@Transactional
	public ComplaintResponse upvote(CleanCityUserDetails user,String id){
		Complaint c=findVisible(user,id);
		if(upvoteRepository.existsById(new ComplaintUpvote.Ids(id,user.getId()))) throw new ApiConflictException("COMPLAINT_ALREADY_UPVOTED","You have already upvoted this complaint.");
		upvoteRepository.save(new ComplaintUpvote(id,user.getId()));
		c.addUpvote();
		return ComplaintResponse.from(c);
	}
	@Transactional
	public ComplaintResponse reopen(CleanCityUserDetails user,String id){
		Complaint c=findOwnedForUpdate(user,id);
		try{c.reopen();}catch(IllegalStateException e){throw new ApiConflictException("INVALID_COMPLAINT_STATE",e.getMessage());}
		return ComplaintResponse.from(c);
	}
	@Transactional
	public ComplaintResponse remind(CleanCityUserDetails user,String id){
		Complaint c=findOwnedForUpdate(user,id);
		try{c.remind(Instant.now());}catch(IllegalStateException e){throw new ApiConflictException("COMPLAINT_REMINDER_LIMIT",e.getMessage());}
		return ComplaintResponse.from(c);
	}
	@Transactional
	public ComplaintResponse rate(CleanCityUserDetails user,String id,ComplaintRatingRequest request){
		Complaint c=findOwnedForUpdate(user,id);
		try{c.rate(request.stars(),request.comment()==null?null:request.comment().trim());}catch(IllegalArgumentException|IllegalStateException e){throw new ApiConflictException("INVALID_COMPLAINT_RATING",e.getMessage());}
		return ComplaintResponse.from(c);
	}
	private Complaint findOwned(CleanCityUserDetails user,String id){Complaint c=complaintRepository.findById(id).orElseThrow(()->new ApiNotFoundException("COMPLAINT_NOT_FOUND","Complaint not found."));if(!c.getUserId().equals(user.getId())||!c.getMunicipalityId().equals(user.getMunicipalityId()))throw new ApiNotFoundException("COMPLAINT_NOT_FOUND","Complaint not found.");return c;}
	private Complaint findOwnedForUpdate(CleanCityUserDetails user,String id){Complaint c=complaintRepository.findForUpdateById(id).orElseThrow(()->new ApiNotFoundException("COMPLAINT_NOT_FOUND","Complaint not found."));if(!c.getUserId().equals(user.getId())||!c.getMunicipalityId().equals(user.getMunicipalityId()))throw new ApiNotFoundException("COMPLAINT_NOT_FOUND","Complaint not found.");return c;}
	private Complaint findVisible(CleanCityUserDetails user,String id){Complaint c=complaintRepository.findForUpdateById(id).orElseThrow(()->new ApiNotFoundException("COMPLAINT_NOT_FOUND","Complaint not found."));if(!c.getMunicipalityId().equals(user.getMunicipalityId())||c.getUserId().equals(user.getId()))throw new ApiNotFoundException("COMPLAINT_NOT_FOUND","Complaint not found.");return c;}
	private static double distanceKm(double lat1,double lon1,double lat2,double lon2){double r=6371.0,dLat=Math.toRadians(lat2-lat1),dLon=Math.toRadians(lon2-lon1);double a=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.sin(dLon/2)*Math.sin(dLon/2);return 2*r*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));}
}
