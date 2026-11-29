package com.cleancity.identity.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;

import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTests {

	@Mock
	private UserAccountRepository userAccountRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private FindByIndexNameSessionRepository<Session> sessionRepository;

	@InjectMocks
	private UserProfileService service;

	@Test
	void profileReadUsesLatestPersistedAccountData() {
		UserAccount account = account("encoded-old-password");
		when(userAccountRepository.findById("user-1")).thenReturn(Optional.of(account));

		SessionUserResponse response = service.getProfile(principal(account));

		assertEquals("Test Citizen", response.name());
		assertEquals("1234567890", response.phone());
		assertEquals("citizen@example.com", response.email());
	}

	@Test
	void profileUpdateTrimsNameAndClearsBlankPhone() {
		UserAccount account = account("encoded-old-password");
		when(userAccountRepository.findForUpdateById("user-1")).thenReturn(Optional.of(account));

		SessionUserResponse response = service.updateProfile(
				principal(account),
				new UpdateProfileRequest("  Updated Name  ", "  "));

		assertEquals("Updated Name", response.name());
		assertNull(response.phone());
		assertEquals("Updated Name", account.getDisplayName());
		assertNull(account.getPhoneNumber());
	}

	@Test
	void wrongCurrentPasswordDoesNotChangePasswordOrRevokeSessions() {
		UserAccount account = account("encoded-old-password");
		when(userAccountRepository.findForUpdateById("user-1")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("wrong-password", "encoded-old-password")).thenReturn(false);

		ApiFieldValidationException exception = assertThrows(
				ApiFieldValidationException.class,
				() -> service.changePassword(
						principal(account),
						new ChangePasswordRequest("wrong-password", "new-password-123"),
						requestWithSession()));

		assertEquals("currentPassword", exception.getField());
		verify(passwordEncoder, never()).encode(any());
		verify(sessionRepository, never()).findByPrincipalName(any());
	}

	@Test
	void passwordChangeRotatesCurrentSessionAndRevokesOtherSessions() {
		UserAccount account = account("encoded-old-password");
		when(userAccountRepository.findForUpdateById("user-1")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("old-password", "encoded-old-password")).thenReturn(true);
		when(passwordEncoder.matches("new-password-123", "encoded-old-password")).thenReturn(false);
		when(passwordEncoder.encode("new-password-123")).thenReturn("encoded-new-password");

		MockHttpServletRequest request = requestWithSession();
		String currentSessionId = request.getSession(false).getId();
		Session currentSession = mock(Session.class);
		Session otherSession = mock(Session.class);
		when(sessionRepository.findByPrincipalName("citizen@example.com"))
				.thenReturn(Map.of(currentSessionId, currentSession, "other-session", otherSession));

		service.changePassword(
				principal(account),
				new ChangePasswordRequest("old-password", "new-password-123"),
				request);

		assertEquals("encoded-new-password", account.getPasswordHash());
		assertNotEquals(currentSessionId, request.getSession(false).getId());
		verify(sessionRepository).deleteById("other-session");
		verify(sessionRepository, never()).deleteById(currentSessionId);
	}

	@Test
	void passwordChangeRejectsBcryptInputsLongerThan72Utf8Bytes() {
		UserAccount account = account("encoded-old-password");
		when(userAccountRepository.findForUpdateById("user-1")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("old-password", "encoded-old-password")).thenReturn(true);

		ApiFieldValidationException exception = assertThrows(
				ApiFieldValidationException.class,
				() -> service.changePassword(
						principal(account),
						new ChangePasswordRequest("old-password", "é".repeat(37)),
						requestWithSession()));

		assertEquals("newPassword", exception.getField());
		verify(passwordEncoder, never()).encode(any());
		verify(sessionRepository, never()).findByPrincipalName(any());
	}

	@Test
	void passwordChangeRejectsReusingTheCurrentPassword() {
		UserAccount account = account("encoded-old-password");
		when(userAccountRepository.findForUpdateById("user-1")).thenReturn(Optional.of(account));
		when(passwordEncoder.matches("old-password", "encoded-old-password")).thenReturn(true);

		ApiFieldValidationException exception = assertThrows(
				ApiFieldValidationException.class,
				() -> service.changePassword(
						principal(account),
						new ChangePasswordRequest("old-password", "old-password"),
						requestWithSession()));

		assertEquals("newPassword", exception.getField());
		verify(passwordEncoder, never()).encode(any());
		verify(sessionRepository, never()).findByPrincipalName(any());
	}

	private UserAccount account(String passwordHash) {
		return new UserAccount(
				"user-1",
				"citizen@example.com",
				"citizen@example.com",
				passwordHash,
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L,
				"1234567890");
	}

	private CleanCityUserDetails principal(UserAccount account) {
		return new CleanCityUserDetails(account);
	}

	private MockHttpServletRequest requestWithSession() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setSession(new MockHttpSession());
		return request;
	}

}
