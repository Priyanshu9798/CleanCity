package com.cleancity.identity.api;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import com.cleancity.identity.EmailAddress;
import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.EmailVerificationToken;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.EmailVerificationTokenRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationEvent;
import com.cleancity.worker.model.WorkerApplicationStatus;
import com.cleancity.worker.repository.WorkerApplicationEventRepository;
import com.cleancity.worker.repository.WorkerApplicationRepository;

@Service
public class EmailVerificationService {

	private final EmailVerificationTokenRepository tokenRepository;
	private final UserAccountRepository userAccountRepository;
	private final WorkerApplicationRepository workerApplicationRepository;
	private final WorkerApplicationEventRepository workerApplicationEventRepository;
	private final VerificationEmailSender emailSender;
	private final Duration verificationTokenTtl;
	private final String publicApiUrl;

	public EmailVerificationService(
			EmailVerificationTokenRepository tokenRepository,
			UserAccountRepository userAccountRepository,
			WorkerApplicationRepository workerApplicationRepository,
			WorkerApplicationEventRepository workerApplicationEventRepository,
			VerificationEmailSender emailSender,
			@Value("${cleancity.identity.verification-token-ttl:30m}") Duration verificationTokenTtl,
			@Value("${cleancity.public-api-url}") String publicApiUrl) {
		this.tokenRepository = tokenRepository;
		this.userAccountRepository = userAccountRepository;
		this.workerApplicationRepository = workerApplicationRepository;
		this.workerApplicationEventRepository = workerApplicationEventRepository;
		this.emailSender = emailSender;
		this.verificationTokenTtl = verificationTokenTtl;
		this.publicApiUrl = publicApiUrl;
	}

	@Transactional
	public void verify(String token) {
		String tokenHash = VerificationTokens.hash(token);
		EmailVerificationToken verificationToken = tokenRepository.findByTokenHashForUpdate(tokenHash)
				.orElseThrow(InvalidVerificationTokenException::new);
		Instant now = Instant.now();

		if (verificationToken.getConsumedAt() != null || !verificationToken.getExpiresAt().isAfter(now)) {
			throw new InvalidVerificationTokenException();
		}

		UserAccount account = verificationToken.getUser();
		account.verifyEmail();
		if (account.getRole() == Role.WORKER) {
			WorkerApplication application = workerApplicationRepository.findForUpdateByUserId(account.getId())
					.orElseThrow(() -> new IllegalStateException(
							"Verified worker is missing its application record."));
			WorkerApplicationStatus previousStatus = application.getStatus();
			if (previousStatus != WorkerApplicationStatus.PENDING_VERIFICATION) {
				throw new IllegalStateException("Worker application is not awaiting email verification.");
			}
			application.markEmailVerified();
			workerApplicationEventRepository.save(new WorkerApplicationEvent(
					UUID.randomUUID().toString(),
					application.getId(),
					account.getId(),
					"EMAIL_VERIFIED",
					previousStatus,
					application.getStatus(),
					null));
		}
		verificationToken.consume(now);
	}

	@Transactional
	public RegistrationAcceptedResponse resend(String email) {
		if (!emailSender.isConfigured()) {
			throw new EmailDeliveryException("Email delivery is not configured.");
		}

		UserAccount account = userAccountRepository
				.findByEmailNormalized(EmailAddress.normalize(email))
				.orElse(null);
		if (account == null
				|| account.isEmailVerified()
				|| account.getAccountStatus() != AccountStatus.PENDING_VERIFICATION
				|| (account.getRole() != Role.CITIZEN && account.getRole() != Role.WORKER)) {
			return RegistrationAcceptedResponse.generic();
		}

		Instant now = Instant.now();
		tokenRepository.invalidateUnusedByUserId(account.getId(), now);
		String rawToken = VerificationTokens.create();
		tokenRepository.save(new EmailVerificationToken(
				account,
				VerificationTokens.hash(rawToken),
				now.plus(verificationTokenTtl)));
		String verificationUrl = UriComponentsBuilder.fromUriString(publicApiUrl)
				.path("/api/auth/verify-email")
				.queryParam("token", rawToken)
				.build()
				.encode()
				.toUriString();
		emailSender.sendVerificationEmail(account.getEmail(), account.getDisplayName(), verificationUrl);

		return RegistrationAcceptedResponse.generic();
	}
}
