package com.cleancity.complaint.api;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.cleancity.identity.security.CleanCityUserDetails;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
	private final ComplaintService service;
	public ComplaintController(ComplaintService service){this.service=service;}
	@PostMapping public ResponseEntity<ComplaintResponse> create(@AuthenticationPrincipal CleanCityUserDetails user,@Valid @RequestBody CreateComplaintRequest request){
		ComplaintResponse response=service.create(user,request);URI location=ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(response.id()).toUri();return ResponseEntity.created(location).body(response);
	}
	@GetMapping("/mine") public List<ComplaintResponse> mine(@AuthenticationPrincipal CleanCityUserDetails user){return service.mine(user);}
	@GetMapping public List<ComplaintResponse> mineAlias(@AuthenticationPrincipal CleanCityUserDetails user){return service.mine(user);}
	@GetMapping("/nearby") public List<ComplaintResponse> nearby(@AuthenticationPrincipal CleanCityUserDetails user,@RequestParam BigDecimal lat,@RequestParam BigDecimal lng,@RequestParam(required=false) String category){return service.nearby(user,lat,lng,category);}
	@GetMapping("/{id}") public ComplaintResponse get(@AuthenticationPrincipal CleanCityUserDetails user,@PathVariable String id){return service.get(user,id);}
	@PostMapping("/{id}/upvote") public ComplaintResponse upvote(@AuthenticationPrincipal CleanCityUserDetails user,@PathVariable String id){return service.upvote(user,id);}
	@PostMapping("/{id}/reopen") public ComplaintResponse reopen(@AuthenticationPrincipal CleanCityUserDetails user,@PathVariable String id){return service.reopen(user,id);}
	@PostMapping("/{id}/remind") public ComplaintResponse remind(@AuthenticationPrincipal CleanCityUserDetails user,@PathVariable String id){return service.remind(user,id);}
	@PostMapping("/{id}/rating") public ComplaintResponse rate(@AuthenticationPrincipal CleanCityUserDetails user,@PathVariable String id,@Valid @RequestBody ComplaintRatingRequest request){return service.rate(user,id,request);}
}
