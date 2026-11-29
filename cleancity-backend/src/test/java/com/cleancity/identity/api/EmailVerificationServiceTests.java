package com.cleancity.identity.api;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.EmailVerificationToken;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.EmailVerificationTokenRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationStatus;
import com.cleancity.worker.repository.WorkerApplicationEventRepository;
import com.cleancity.worker.repository.WorkerApplicationRepository;

class EmailVerificationServiceTests {

	private final EmailVerificationTokenRepository repository = mock(EmailVerificationTokenRepository.class);
	private final UserAccountRepository userRepository = mock(UserAccountRepository.class);
	private final WorkerApplicationRepository workerApplicationRepository = mock(WorkerApplicationRepository.class);
	private final WorkerApplicationEventRepository workerApplicationEventRepository =
			mock(WorkerApplicationEventRepository.class);
	private final VerificationEmailSender emailSender = mock(VerificationEmailSender.class);
	private final EmailVerificationService service = new EmailVerificationService(
			repository,
			userRepository,
			workerApplicationRepository,
			workerApplicationEventRepository,
			emailSender,
			java.time.Duration.ofMinutes(30),
			"http://localhost:9090");

	@Test
	void verificationActivatesCitizenAndTokenCanOnlyBeUsedOnce() {
		String rawToken = "single-use-verification-token";
		UserAccount account = account();
		EmailVerificationToken token = new EmailVerificationToken(
				account,
				VerificationTokens.hash(rawToken),
				Instant.now().plusSeconds(600));
		when(repository.findByTokenHashForUpdate(VerificationTokens.hash(rawToken)))
				.thenReturn(Optional.of(token));

		service.verify(rawToken);

		assertTrue(account.isEmailVerified());
		assertEquals(AccountStatus.ACTIVE, account.getAccountStatus());
		assertNotNull(token.getConsumedAt());
		assertThrows(InvalidVerificationTokenException.class, () -> service.verify(rawToken));
	}

	@Test
	void expiredTokenIsRejectedWithoutActivatingAccount() {
		String rawToken = "expired-verification-token";
		UserAccount account = account();
		EmailVerificationToken token = new EmailVerificationToken(
				account,
				VerificationTokens.hash(rawToken),
				Instant.now().minusSeconds(1));
		when(repository.findByTokenHashForUpdate(VerificationTokens.hash(rawToken)))
				.thenReturn(Optional.of(token));

		assertThrows(InvalidVerificationTokenException.class, () -> service.verify(rawToken));
		assertFalse(account.isEmailVerified());
		assertNull(token.getConsumedAt());
	}

	@Test
	void verifiedWorkerMovesToApprovalQueueWithoutBecomingActive() {
		String rawToken = "worker-verification-token";
		UserAccount account = new UserAccount(
				"worker-1",
				"worker@example.com",
				"worker@example.com",
				"{bcrypt}test-hash",
				"Test Worker",
				Role.WORKER,
				AccountStatus.PENDING_VERIFICATION,
				false,
				1L,
				48L);
		WorkerApplication application = new WorkerApplication("application-1", account, "Waste collection experience");
		EmailVerificationToken token = new EmailVerificationToken(
				account,
				VerificationTokens.hash(rawToken),
				Instant.now().plusSeconds(600));
		when(repository.findByTokenHashForUpdate(VerificationTokens.hash(rawToken)))
				.thenReturn(Optional.of(token));
		when(workerApplicationRepository.findForUpdateByUserId("worker-1"))
				.thenReturn(Optional.of(application));

		service.verify(rawToken);

		assertTrue(account.isEmailVerified());
		assertEquals(AccountStatus.PENDING_APPROVAL, account.getAccountStatus());
		assertEquals(WorkerApplicationStatus.PENDING, application.getStatus());
		verify(workerApplicationEventRepository).save(any());
	}

	@Test
	void resendReplacesExistingUnusedTokenWithoutRevealingAccountState() {
		UserAccount account = account();
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findByEmailNormalized("citizen@example.com")).thenReturn(Optional.of(account));
		AtomicReference<EmailVerificationToken> savedToken = new AtomicReference<>();
		when(repository.save(any(EmailVerificationToken.class))).thenAnswer(invocation -> {
			EmailVerificationToken token = invocation.getArgument(0);
			savedToken.set(token);
			return token;
		});

		RegistrationAcceptedResponse response = service.resend(" CITIZEN@Example.com ");

		assertEquals(RegistrationAcceptedResponse.generic(), response);
		verify(repository).invalidateUnusedByUserId(eq("user-1"), any(Instant.class));
		assertNotNull(savedToken.get());
		verify(emailSender).sendVerificationEmail(
				eq("citizen@example.com"),
				eq("Test Citizen"),
				org.mockito.ArgumentMatchers.argThat(url -> url.startsWith(
						"http://localhost:9090/api/auth/verify-email?token=")));
	}

	@Test
	void resendForUnknownAccountReturnsSameGenericResponseWithoutEmail() {
		when(emailSender.isConfigured()).thenReturn(true);
		when(userRepository.findByEmailNormalized("missing@example.com")).thenReturn(Optional.empty());

		assertEquals(RegistrationAcceptedResponse.generic(), service.resend("missing@example.com"));

		verify(repository, never()).save(any(EmailVerificationToken.class));
		verify(emailSender, never()).sendVerificationEmail(any(), any(), any());
	}

	private UserAccount account() {
		return new UserAccount(
				"user-1",
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}test-hash",
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.PENDING_VERIFICATION,
				false,
				1L,
				null);
	}
}
