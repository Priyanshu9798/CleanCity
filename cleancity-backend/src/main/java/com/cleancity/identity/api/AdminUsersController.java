package com.cleancity.identity.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cleancity.identity.model.Role;
import com.cleancity.identity.security.CleanCityUserDetails;

@Validated
@RestController
@RequestMapping("/api/admin/admin-users")
public class AdminUsersController {

	private final AdminUserProvisioningService provisioningService;

	public AdminUsersController(AdminUserProvisioningService provisioningService) {
		this.provisioningService = provisioningService;
	}

	@GetMapping
	public AdminUserPageResponse list(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@RequestParam(required = false) Role role,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return provisioningService.list(manager, role, page, size);
	}

	@PostMapping
	public ResponseEntity<AdminInvitationResponse> invite(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@Valid @RequestBody CreateAdminInvitationRequest request) {
		return ResponseEntity.accepted().body(provisioningService.invite(manager, request));
	}

	@PostMapping("/{userId}/resend-invitation")
	public ResponseEntity<AdminInvitationResponse> resendInvitation(
			@AuthenticationPrincipal CleanCityUserDetails manager,
			@PathVariable String userId) {
		return ResponseEntity.accepted().body(provisioningService.resendInvitation(manager, userId));
	}
}
