package com.cleancity.identity.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.AdminInvitation;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.AdminInvitationRepository;
import com.cleancity.identity.repository.MunicipalityRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.municipality.repository.WardRepository;

class AdminUserProvisioningServiceTests {

	private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
	private final AdminInvitationRepository invitationRepository = mock(AdminInvitationRepository.class);
	private final MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
	private final WardRepository wardRepository = mock(WardRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final VerificationEmailSender emailSender = mock(VerificationEmailSender.class);
	private final AdminUserProvisioningService service = new AdminUserProvisioningService(
			userRepository,
			invitationRepository,
			municipalityRepository,
			wardRepository,
			passwordEncoder,
			emailSender,
			Duration.ofHours(24),
			"http://localhost:9090");

	@Test
	void superAdminCreatesScopedInvitationWithoutReturningOrStoringRawToken() {
		UserAccount superAdmin = account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true);
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findForUpdateById("root-1")).thenReturn(Optional.of(superAdmin));
		when(userRepository.existsByEmailNormalized("city@example.com")).thenReturn(false);
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(passwordEncoder.encode(any(CharSequence.class))).thenReturn("$2a$12$placeholder");
		when(userRepository.saveAndFlush(any(UserAccount.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(invitationRepository.saveAndFlush(any(AdminInvitation.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		AdminInvitationResponse response = service.invite(
				principal(superAdmin),
				new CreateAdminInvitationRequest(
						"City Manager",
						"City@Example.com",
						Role.CITY_ADMIN,
						1L,
						null));

		assertEquals(Role.CITY_ADMIN.name(), response.user().role());
		assertEquals(AccountStatus.PENDING_VERIFICATION.name(), response.user().accountStatus());
		assertFalse(response.user().emailVerified());
		assertTrue(response.expiresAt().isAfter(Instant.now()));
		ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);
		verify(userRepository).saveAndFlush(accountCaptor.capture());
		assertEquals("city@example.com", accountCaptor.getValue().getEmailNormalized());
		assertEquals("$2a$12$placeholder", accountCaptor.getValue().getPasswordHash());

		ArgumentCaptor<AdminInvitation> invitationCaptor = ArgumentCaptor.forClass(AdminInvitation.class);
		verify(invitationRepository).saveAndFlush(invitationCaptor.capture());
		ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
		verify(emailSender).sendAdminInvitationEmail(any(), any(), urlCaptor.capture(), any());
		String url = urlCaptor.getValue();
		String rawToken = url.substring(url.indexOf("token=") + "token=".length());
		assertEquals(64, invitationCaptor.getValue().getTokenHash().length());
		assertNotEquals(rawToken, invitationCaptor.getValue().getTokenHash());
		assertEquals(VerificationTokens.hash(rawToken), invitationCaptor.getValue().getTokenHash());
	}

	@Test
	void cityAdminCanInviteOnlyWardOfficersInOwnMunicipality() {
		UserAccount cityAdmin = account("city-1", Role.CITY_ADMIN, 1L, null, AccountStatus.ACTIVE, true);
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findForUpdateById("city-1")).thenReturn(Optional.of(cityAdmin));
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(wardRepository.findByIdAndMunicipalityId(48L, 1L))
				.thenReturn(Optional.of(mock(com.cleancity.municipality.model.Ward.class)));
		when(userRepository.existsByEmailNormalized("officer@example.com")).thenReturn(false);
		when(passwordEncoder.encode(any(CharSequence.class))).thenReturn("$2a$12$placeholder");
		when(userRepository.saveAndFlush(any(UserAccount.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(invitationRepository.saveAndFlush(any(AdminInvitation.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		service.invite(
				principal(cityAdmin),
				new CreateAdminInvitationRequest(
						"Ward Officer",
						"officer@example.com",
						Role.WARD_OFFICER,
						1L,
						48L));

		verify(userRepository).saveAndFlush(any(UserAccount.class));
	}

	@Test
	void cityAdminCannotInviteAnotherCityAdmin() {
		UserAccount cityAdmin = account("city-1", Role.CITY_ADMIN, 1L, null, AccountStatus.ACTIVE, true);
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findForUpdateById("city-1")).thenReturn(Optional.of(cityAdmin));

		assertThrows(
				ApiForbiddenException.class,
				() -> service.invite(
						principal(cityAdmin),
						new CreateAdminInvitationRequest(
								"Other City Manager",
								"other@example.com",
								Role.CITY_ADMIN,
								1L,
								null)));

		verify(userRepository, never()).saveAndFlush(any(UserAccount.class));
	}

	@Test
	void cityAdminListsOnlyWardOfficersInOwnMunicipality() {
		UserAccount cityAdmin = account("city-1", Role.CITY_ADMIN, 1L, null, AccountStatus.ACTIVE, true);
		when(userRepository.findById("city-1")).thenReturn(Optional.of(cityAdmin));
		when(userRepository.findAdminUsers(
				eq(java.util.List.of(Role.WARD_OFFICER)),
				eq(1L),
				eq(null),
				eq(Role.WARD_OFFICER),
				any(Pageable.class)))
				.thenReturn(Page.empty());

		service.list(principal(cityAdmin), Role.WARD_OFFICER, 0, 20);

		verify(userRepository).findAdminUsers(
				eq(java.util.List.of(Role.WARD_OFFICER)),
				eq(1L),
				eq(null),
				eq(Role.WARD_OFFICER),
				any(Pageable.class));
		assertThrows(
				ApiForbiddenException.class,
				() -> service.list(principal(cityAdmin), Role.CITY_ADMIN, 0, 20));
	}

	@Test
	void resendingInvitationInvalidatesEarlierUnusedTokens() {
		UserAccount root = account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true);
		UserAccount invited = account(
				"city-1",
				Role.CITY_ADMIN,
				1L,
				null,
				AccountStatus.PENDING_VERIFICATION,
				false);
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findForUpdateById("root-1")).thenReturn(Optional.of(root));
		when(userRepository.findForUpdateById("city-1")).thenReturn(Optional.of(invited));
		when(invitationRepository.saveAndFlush(any(AdminInvitation.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		AdminInvitationResponse response = service.resendInvitation(principal(root), "city-1");

		assertEquals("city-1", response.user().id());
		verify(invitationRepository).invalidateUnusedByUserId(eq("city-1"), any(Instant.class));
		verify(invitationRepository).saveAndFlush(any(AdminInvitation.class));
		verify(emailSender).sendAdminInvitationEmail(any(), any(), any(), any());
	}

	@Test
	void invitationRejectsWardOutsideSelectedMunicipalityBeforeCreatingAccount() {
		UserAccount root = account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true);
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findForUpdateById("root-1")).thenReturn(Optional.of(root));
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(wardRepository.findByIdAndMunicipalityId(999L, 1L)).thenReturn(Optional.empty());

		assertThrows(
				ApiFieldValidationException.class,
				() -> service.invite(
						principal(root),
						new CreateAdminInvitationRequest(
								"Ward Officer",
								"officer@example.com",
								Role.WARD_OFFICER,
								1L,
								999L)));

		verify(userRepository, never()).saveAndFlush(any(UserAccount.class));
	}

	@Test
	void acceptingInvitationSetsPasswordVerifiesEmailAndConsumesToken() {
		UserAccount invited = account(
				"admin-1",
				Role.WARD_OFFICER,
				1L,
				48L,
				AccountStatus.PENDING_VERIFICATION,
				false);
		AdminInvitation invitation = new AdminInvitation(
				invited,
				account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true),
				VerificationTokens.hash("one-time-token"),
				Instant.now().plusSeconds(600));
		when(invitationRepository.findForUpdateByTokenHash(VerificationTokens.hash("one-time-token")))
				.thenReturn(Optional.of(invitation));
		when(passwordEncoder.encode("VeryStrongPass123"))
				.thenReturn("$2a$12$newly-encoded");

		AdminInvitationAcceptedResponse response =
				service.accept(new AcceptAdminInvitationRequest("one-time-token", "VeryStrongPass123"));

		assertEquals("Invitation accepted. You can now sign in.", response.message());
		assertTrue(invited.isEmailVerified());
		assertEquals(AccountStatus.ACTIVE, invited.getAccountStatus());
		assertEquals("$2a$12$newly-encoded", invited.getPasswordHash());
		assertNotNull(invitation.getConsumedAt());
		assertThrows(
				InvalidVerificationTokenException.class,
				() -> service.accept(new AcceptAdminInvitationRequest("one-time-token", "VeryStrongPass123")));
	}

	@Test
	void expiredInvitationCannotActivateAccount() {
		UserAccount invited = account(
				"admin-1",
				Role.CITY_ADMIN,
				1L,
				null,
				AccountStatus.PENDING_VERIFICATION,
				false);
		AdminInvitation invitation = new AdminInvitation(
				invited,
				account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true),
				VerificationTokens.hash("expired-token"),
				Instant.now().minusSeconds(1));
		when(invitationRepository.findForUpdateByTokenHash(VerificationTokens.hash("expired-token")))
				.thenReturn(Optional.of(invitation));

		assertThrows(
				InvalidVerificationTokenException.class,
				() -> service.accept(new AcceptAdminInvitationRequest("expired-token", "VeryStrongPass123")));

		assertFalse(invited.isEmailVerified());
		assertEquals(AccountStatus.PENDING_VERIFICATION, invited.getAccountStatus());
		assertNull(invitation.getConsumedAt());
	}

	@Test
	void acceptanceRejectsPasswordsOverTheBcryptUtf8ByteLimit() {
		UserAccount invited = account(
				"admin-1",
				Role.CITY_ADMIN,
				1L,
				null,
				AccountStatus.PENDING_VERIFICATION,
				false);
		AdminInvitation invitation = new AdminInvitation(
				invited,
				account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true),
				VerificationTokens.hash("large-password-token"),
				Instant.now().plusSeconds(600));
		when(invitationRepository.findForUpdateByTokenHash(VerificationTokens.hash("large-password-token")))
				.thenReturn(Optional.of(invitation));

		assertThrows(
				ApiFieldValidationException.class,
				() -> service.accept(new AcceptAdminInvitationRequest(
						"large-password-token",
						"é".repeat(37))));

		assertFalse(invited.isEmailVerified());
		assertNull(invitation.getConsumedAt());
	}

	@Test
	void duplicateEmailCannotCreateAnotherAdmin() {
		UserAccount root = account("root-1", Role.SUPER_ADMIN, null, null, AccountStatus.ACTIVE, true);
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findForUpdateById("root-1")).thenReturn(Optional.of(root));
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(userRepository.existsByEmailNormalized("city@example.com")).thenReturn(true);

		assertThrows(
				ApiConflictException.class,
				() -> service.invite(
						principal(root),
						new CreateAdminInvitationRequest(
								"City Manager",
								"city@example.com",
								Role.CITY_ADMIN,
								1L,
								null)));

		verify(userRepository, never()).saveAndFlush(any(UserAccount.class));
	}

	private CleanCityUserDetails principal(UserAccount account) {
		return new CleanCityUserDetails(account);
	}

	private UserAccount account(
			String id,
			Role role,
			Long municipalityId,
			Long wardId,
			AccountStatus status,
			boolean emailVerified) {
		return new UserAccount(
				id,
				id + "@example.com",
				id + "@example.com",
				"$2a$12$placeholder",
				id,
				role,
				status,
				emailVerified,
				municipalityId,
				wardId);
	}
}
