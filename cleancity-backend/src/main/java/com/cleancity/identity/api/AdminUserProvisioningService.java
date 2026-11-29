package com.cleancity.identity.api;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.EmailAddress;
import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.AdminInvitation;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.AdminInvitationRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.identity.repository.MunicipalityRepository;
import com.cleancity.municipality.repository.WardRepository;

@Service
public class AdminUserProvisioningService {

	private final UserAccountRepository userRepository;
	private final AdminInvitationRepository invitationRepository;
	private final MunicipalityRepository municipalityRepository;
	private final WardRepository wardRepository;
	private final PasswordEncoder passwordEncoder;
	private final VerificationEmailSender emailSender;
	private final Duration invitationTtl;
	private final String publicApiUrl;

	public AdminUserProvisioningService(
			UserAccountRepository userRepository,
			AdminInvitationRepository invitationRepository,
			MunicipalityRepository municipalityRepository,
			WardRepository wardRepository,
			PasswordEncoder passwordEncoder,
			VerificationEmailSender emailSender,
			@Value("${cleancity.identity.admin-invitation-ttl:24h}") Duration invitationTtl,
			@Value("${cleancity.public-api-url}") String publicApiUrl) {
		this.userRepository = userRepository;
		this.invitationRepository = invitationRepository;
		this.municipalityRepository = municipalityRepository;
		this.wardRepository = wardRepository;
		this.passwordEncoder = passwordEncoder;
		this.emailSender = emailSender;
		this.invitationTtl = invitationTtl;
		this.publicApiUrl = publicApiUrl;
		if (invitationTtl.isZero() || invitationTtl.isNegative()) {
			throw new IllegalArgumentException("Administrator invitation lifetime must be positive.");
		}
	}

	@Transactional(readOnly = true)
	public AdminUserPageResponse list(
			CleanCityUserDetails principal,
			Role roleFilter,
			int page,
			int size) {
		UserAccount manager = findManager(principal.getId(), false);
		List<Role> manageableRoles = manageableRoles(manager.getRole());
		if (roleFilter != null && !manageableRoles.contains(roleFilter)) {
			throw new ApiForbiddenException();
		}
		Long municipalityId = manager.getRole() == Role.CITY_ADMIN ? manager.getMunicipalityId() : null;
		if (manager.getRole() == Role.CITY_ADMIN && municipalityId == null) {
			throw new ApiForbiddenException();
		}
		Pageable pageable = PageRequest.of(
				page,
				size,
				Sort.by(Sort.Order.asc("displayName"), Sort.Order.asc("id")));
		Page<UserAccount> users = userRepository.findAdminUsers(
				manageableRoles,
				municipalityId,
				null,
				roleFilter,
				pageable);
		return AdminUserPageResponse.from(users);
	}

	@Transactional
	public AdminInvitationResponse invite(
			CleanCityUserDetails principal,
			CreateAdminInvitationRequest request) {
		requireEmailDelivery();
		UserAccount manager = findManager(principal.getId(), true);
		List<Role> manageableRoles = manageableRoles(manager.getRole());
		if (!manageableRoles.contains(request.role())) {
			throw new ApiForbiddenException();
		}
		validateAssignmentScope(manager, request.role(), request.municipalityId());
		validateGeography(request.role(), request.municipalityId(), request.wardId());

		String normalizedEmail = EmailAddress.normalize(request.email());
		if (normalizedEmail.endsWith("@cleancity.demo")) {
			throw new ApiFieldValidationException("email", "Demo accounts cannot be provisioned as administrators.");
		}
		if (userRepository.existsByEmailNormalized(normalizedEmail)) {
			throw new ApiConflictException(
					"ADMIN_ACCOUNT_EXISTS",
					"An account already uses this email address.");
		}

		UserAccount user = new UserAccount(
				UUID.randomUUID().toString(),
				request.email().trim(),
				normalizedEmail,
				passwordEncoder.encode(VerificationTokens.create()),
				request.name().trim(),
				request.role(),
				AccountStatus.PENDING_VERIFICATION,
				false,
				request.municipalityId(),
				request.wardId());
		userRepository.saveAndFlush(user);
		return createInvitation(user, manager);
	}

	@Transactional
	public AdminInvitationResponse resendInvitation(CleanCityUserDetails principal, String userId) {
		requireEmailDelivery();
		UserAccount manager = findManager(principal.getId(), true);
		List<Role> manageableRoles = manageableRoles(manager.getRole());
		UserAccount user = userRepository.findForUpdateById(userId)
				.orElseThrow(() -> adminUserNotFound());
		if (!manageableRoles.contains(user.getRole())
				|| (manager.getRole() == Role.CITY_ADMIN
						&& !manager.getMunicipalityId().equals(user.getMunicipalityId()))) {
			throw new ApiNotFoundException("ADMIN_USER_NOT_FOUND", "Administrator account not found.");
		}
		if (user.isEmailVerified() || user.getAccountStatus() != AccountStatus.PENDING_VERIFICATION) {
			throw new ApiConflictException(
					"ADMIN_INVITATION_NOT_PENDING",
					"Only an administrator with a pending invitation can be re-invited.");
		}
		invitationRepository.invalidateUnusedByUserId(user.getId(), Instant.now());
		return createInvitation(user, manager);
	}

	@Transactional
	public AdminInvitationAcceptedResponse accept(AcceptAdminInvitationRequest request) {
		String tokenHash = VerificationTokens.hash(request.token());
		AdminInvitation invitation = invitationRepository.findForUpdateByTokenHash(tokenHash)
				.orElseThrow(InvalidVerificationTokenException::new);
		Instant now = Instant.now();
		if (invitation.getConsumedAt() != null || !invitation.getExpiresAt().isAfter(now)) {
			throw new InvalidVerificationTokenException();
		}
		String password = request.password();
		if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ApiFieldValidationException(
					"password",
					"Password must be at least 12 characters and no more than 72 UTF-8 bytes.");
		}

		UserAccount invitedUser = invitation.getUser();
		if ((invitedUser.getRole() != Role.CITY_ADMIN && invitedUser.getRole() != Role.WARD_OFFICER)
				|| invitedUser.isEmailVerified()
				|| invitedUser.getAccountStatus() != AccountStatus.PENDING_VERIFICATION) {
			throw new InvalidVerificationTokenException();
		}
		invitedUser.acceptAdminInvitation(passwordEncoder.encode(password));
		invitation.consume(now);
		return AdminInvitationAcceptedResponse.accepted();
	}

	private AdminInvitationResponse createInvitation(UserAccount user, UserAccount manager) {
		String token = VerificationTokens.create();
		Instant expiresAt = Instant.now().plus(invitationTtl);
		AdminInvitation invitation = invitationRepository.saveAndFlush(new AdminInvitation(
				user,
				manager,
				VerificationTokens.hash(token),
				expiresAt));
		String invitationUrl = UriComponentsBuilder.fromUriString(publicApiUrl)
				.path("/api/auth/accept-admin-invitation")
				.queryParam("token", token)
				.build()
				.encode()
				.toUriString();
		emailSender.sendAdminInvitationEmail(
				user.getEmail(),
				user.getDisplayName(),
				invitationUrl,
				invitationTtl);
		return new AdminInvitationResponse(AdminUserResponse.from(user), invitation.getExpiresAt());
	}

	private void validateGeography(Role role, Long municipalityId, Long wardId) {
		if (!municipalityRepository.existsById(municipalityId)) {
			throw new ApiFieldValidationException("municipalityId", "Select an available municipality.");
		}
		if (role == Role.WARD_OFFICER) {
			if (wardId == null
					|| wardRepository.findByIdAndMunicipalityId(wardId, municipalityId).isEmpty()) {
				throw new ApiFieldValidationException("wardId", "Select a ward in the chosen municipality.");
			}
		} else if (wardId != null) {
			throw new ApiFieldValidationException("wardId", "City administrators are assigned to a municipality, not a ward.");
		}
	}

	private void validateAssignmentScope(
			UserAccount manager,
			Role targetRole,
			Long municipalityId) {
		if (manager.getRole() == Role.CITY_ADMIN
				&& (manager.getMunicipalityId() == null
						|| !manager.getMunicipalityId().equals(municipalityId)
						|| targetRole != Role.WARD_OFFICER)) {
			throw new ApiForbiddenException();
		}
		if (manager.getRole() != Role.CITY_ADMIN && manager.getRole() != Role.SUPER_ADMIN) {
			throw new ApiForbiddenException();
		}
	}

	private UserAccount findManager(String userId, boolean lock) {
		UserAccount manager = (lock
						? userRepository.findForUpdateById(userId)
						: userRepository.findById(userId))
				.orElseThrow(ApiForbiddenException::new);
		if (!manager.isEmailVerified() || manager.getAccountStatus() != AccountStatus.ACTIVE) {
			throw new ApiForbiddenException();
		}
		manageableRoles(manager.getRole());
		if (manager.getRole() == Role.CITY_ADMIN && manager.getMunicipalityId() == null) {
			throw new ApiForbiddenException();
		}
		return manager;
	}

	private List<Role> manageableRoles(Role managerRole) {
		return switch (managerRole) {
			case SUPER_ADMIN -> List.of(Role.CITY_ADMIN, Role.WARD_OFFICER);
			case CITY_ADMIN -> List.of(Role.WARD_OFFICER);
			default -> throw new ApiForbiddenException();
		};
	}

	private void requireEmailDelivery() {
		if (!emailSender.isConfigured()) {
			throw new EmailDeliveryException("Email delivery is not configured.");
		}
	}

	private ApiNotFoundException adminUserNotFound() {
		return new ApiNotFoundException("ADMIN_USER_NOT_FOUND", "Administrator account not found.");
	}
}
