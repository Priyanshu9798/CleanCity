package com.cleancity.identity.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.EmailVerificationToken;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.EmailVerificationTokenRepository;
import com.cleancity.identity.repository.MunicipalityRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.api.RegisterWorkerRequest;
import com.cleancity.municipality.model.Ward;
import com.cleancity.municipality.repository.WardRepository;
import com.cleancity.worker.repository.WorkerApplicationEventRepository;
import com.cleancity.worker.repository.WorkerApplicationRepository;

class RegistrationServiceTests {

	private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
	private final MunicipalityRepository municipalityRepository = mock(MunicipalityRepository.class);
	private final EmailVerificationTokenRepository tokenRepository = mock(EmailVerificationTokenRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final VerificationEmailSender emailSender = mock(VerificationEmailSender.class);
	private final WardRepository wardRepository = mock(WardRepository.class);
	private final WorkerApplicationRepository workerApplicationRepository = mock(WorkerApplicationRepository.class);
	private final WorkerApplicationEventRepository workerApplicationEventRepository =
			mock(WorkerApplicationEventRepository.class);
	private final RegistrationService service = new RegistrationService(
			userRepository,
			municipalityRepository,
			tokenRepository,
			passwordEncoder,
			emailSender,
			wardRepository,
			workerApplicationRepository,
			workerApplicationEventRepository,
			Duration.ofMinutes(30),
			"http://localhost:9090");

	@Test
	void citizenRegistrationStoresHashedPasswordAndTokenAndSendsVerificationLink() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.existsByEmailNormalized("person@example.com")).thenReturn(false);
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(passwordEncoder.encode("long-enough-password")).thenReturn("{bcrypt}encoded-password");
		when(userRepository.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));
		AtomicReference<EmailVerificationToken> savedToken = new AtomicReference<>();
		when(tokenRepository.save(any(EmailVerificationToken.class))).thenAnswer(invocation -> {
			EmailVerificationToken token = invocation.getArgument(0);
			savedToken.set(token);
			return token;
		});

		RegistrationAcceptedResponse response = service.registerCitizen(new RegisterCitizenRequest(
				"  Example Citizen ",
				" Person@Example.com ",
				"long-enough-password",
				1L));

		assertEquals(RegistrationAcceptedResponse.generic(), response);
		verify(passwordEncoder).encode("long-enough-password");
		ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);
		verify(userRepository).save(accountCaptor.capture());
		UserAccount savedUser = accountCaptor.getValue();
		assertEquals(Role.CITIZEN, savedUser.getRole());
		assertEquals(AccountStatus.PENDING_VERIFICATION, savedUser.getAccountStatus());
		assertEquals("person@example.com", savedUser.getEmailNormalized());

		assertEquals(64, savedToken.get().getTokenHash().length());
		verify(emailSender).sendVerificationEmail(
				org.mockito.ArgumentMatchers.eq("Person@Example.com"),
				org.mockito.ArgumentMatchers.eq("Example Citizen"),
				org.mockito.ArgumentMatchers.argThat(url -> url.startsWith(
						"http://localhost:9090/api/auth/verify-email?token=")));
	}

	@Test
	void duplicateEmailReturnsSameGenericResponseWithoutSendingAnotherEmail() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.existsByEmailNormalized("person@example.com")).thenReturn(true);

		RegistrationAcceptedResponse response = service.registerCitizen(new RegisterCitizenRequest(
				"Example Citizen",
				"person@example.com",
				"long-enough-password",
				1L));

		assertEquals(RegistrationAcceptedResponse.generic(), response);
		verify(userRepository, never()).save(any(UserAccount.class));
		verify(tokenRepository, never()).save(any(EmailVerificationToken.class));
		verify(emailSender, never()).sendVerificationEmail(any(), any(), any());
	}

	@Test
	void registrationRejectsUnknownMunicipalityAndDoesNotPersistAccount() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.existsByEmailNormalized("person@example.com")).thenReturn(false);
		when(municipalityRepository.existsById(999L)).thenReturn(false);

		InvalidRegistrationException exception = assertThrows(
				InvalidRegistrationException.class,
				() -> service.registerCitizen(new RegisterCitizenRequest(
						"Example Citizen",
						"person@example.com",
						"long-enough-password",
						999L)));

		assertEquals("municipalityId", exception.getField());
		verify(userRepository, never()).save(any(UserAccount.class));
	}

	@Test
	void registrationDoesNotCreateAccountWhenEmailDeliveryIsDisabled() {
		when(emailSender.isConfigured()).thenReturn(false);

		assertThrows(
				EmailDeliveryException.class,
				() -> service.registerCitizen(new RegisterCitizenRequest(
						"Example Citizen",
						"person@example.com",
						"long-enough-password",
						1L)));

		verify(userRepository, never()).save(any(UserAccount.class));
	}

	@Test
	void registrationRejectsPasswordsThatExceedBcryptByteLimit() {
		when(emailSender.isConfigured()).thenReturn(true);

		assertThrows(
				InvalidRegistrationException.class,
				() -> service.registerCitizen(new RegisterCitizenRequest(
						"Example Citizen",
						"person@example.com",
						"é".repeat(37),
						1L)));

		verify(userRepository, never()).save(any(UserAccount.class));
	}

	@Test
	void generatedVerificationUrlDoesNotPersistTheRawToken() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.existsByEmailNormalized("person@example.com")).thenReturn(false);
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(passwordEncoder.encode("long-enough-password")).thenReturn("{bcrypt}encoded-password");
		when(userRepository.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));
		AtomicReference<EmailVerificationToken> savedToken = new AtomicReference<>();
		when(tokenRepository.save(any(EmailVerificationToken.class))).thenAnswer(invocation -> {
			EmailVerificationToken token = invocation.getArgument(0);
			savedToken.set(token);
			return token;
		});

		service.registerCitizen(new RegisterCitizenRequest(
				"Example Citizen",
				"person@example.com",
				"long-enough-password",
				1L));

		org.mockito.ArgumentCaptor<String> urlCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(emailSender).sendVerificationEmail(any(), any(), urlCaptor.capture());
		String rawToken = urlCaptor.getValue().substring(urlCaptor.getValue().indexOf("token=") + 6);
		assertEquals(64, savedToken.get().getTokenHash().length());
		org.junit.jupiter.api.Assertions.assertNotEquals(rawToken, savedToken.get().getTokenHash());
		assertEquals(VerificationTokens.hash(rawToken), savedToken.get().getTokenHash());
	}

	@Test
	void workerRegistrationCreatesPendingApplicationAndVerificationEmail() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.existsByEmailNormalized("worker@example.com")).thenReturn(false);
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(wardRepository.findByIdAndMunicipalityId(48L, 1L)).thenReturn(
				java.util.Optional.of(mock(Ward.class)));
		when(passwordEncoder.encode("long-enough-password")).thenReturn("{bcrypt}encoded-password");
		when(userRepository.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(workerApplicationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

		service.registerWorker(new RegisterWorkerRequest(
				"Example Worker",
				"worker@example.com",
				"long-enough-password",
				1L,
				48L,
				"Collection experience"));

		ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);
		verify(userRepository).save(accountCaptor.capture());
		UserAccount savedUser = accountCaptor.getValue();
		assertEquals(Role.WORKER, savedUser.getRole());
		assertEquals(AccountStatus.PENDING_VERIFICATION, savedUser.getAccountStatus());
		assertEquals(48L, savedUser.getWardId());
		verify(workerApplicationRepository).save(any());
		verify(workerApplicationEventRepository).save(any());
		verify(tokenRepository).save(any(EmailVerificationToken.class));
		verify(emailSender).sendVerificationEmail(any(), any(), any());
	}

	@Test
	void workerRegistrationRejectsWardOutsideSelectedMunicipality() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.existsByEmailNormalized("worker@example.com")).thenReturn(false);
		when(municipalityRepository.existsById(1L)).thenReturn(true);
		when(wardRepository.findByIdAndMunicipalityId(999L, 1L)).thenReturn(java.util.Optional.empty());

		InvalidRegistrationException exception = org.junit.jupiter.api.Assertions.assertThrows(
				InvalidRegistrationException.class,
				() -> service.registerWorker(new RegisterWorkerRequest(
						"Example Worker",
						"worker@example.com",
						"long-enough-password",
						1L,
						999L,
						"Collection experience")));

		assertEquals("wardId", exception.getField());
		verify(userRepository, never()).save(any(UserAccount.class));
		verify(workerApplicationRepository, never()).save(any());
	}
}
