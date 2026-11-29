package com.cleancity.identity.api;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.security.CleanCityUserDetails;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping("/api/users")
public class CurrentUserController {

	private final UserProfileService userProfileService;
	private final AccountDeletionService accountDeletionService;

	public CurrentUserController(
			UserProfileService userProfileService,
			AccountDeletionService accountDeletionService) {
		this.userProfileService = userProfileService;
		this.accountDeletionService = accountDeletionService;
	}

	@GetMapping("/me")
	public SessionUserResponse currentUser(@AuthenticationPrincipal CleanCityUserDetails user) {
		return userProfileService.getProfile(user);
	}

	@PutMapping("/me")
	public SessionUserResponse updateProfile(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@Valid @RequestBody UpdateProfileRequest request) {
		return userProfileService.updateProfile(user, request);
	}

	@PostMapping("/me/change-password")
	public ResponseEntity<Void> changePassword(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@Valid @RequestBody ChangePasswordRequest request,
			HttpServletRequest servletRequest) {
		userProfileService.changePassword(user, request, servletRequest);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/me/delete-request")
	public ResponseEntity<Void> requestDeletion(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@Valid @RequestBody DeleteAccountRequest request) {
		accountDeletionService.requestDeletion(user, request);
		return ResponseEntity.accepted().build();
	}
}
