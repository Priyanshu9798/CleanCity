package com.cleancity.identity.api;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import com.cleancity.identity.repository.MunicipalityRepository;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.municipality.repository.WardRepository;
import com.cleancity.worker.model.WorkerApplication;
import com.cleancity.worker.model.WorkerApplicationEvent;
import com.cleancity.worker.model.WorkerApplicationStatus;
import com.cleancity.worker.repository.WorkerApplicationEventRepository;
import com.cleancity.worker.repository.WorkerApplicationRepository;

@Service
public class RegistrationService {

	private final UserAccountRepository userAccountRepository;
	private final MunicipalityRepository municipalityRepository;
	private final EmailVerificationTokenRepository verificationTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final VerificationEmailSender emailSender;
	private final WardRepository wardRepository;
	private final WorkerApplicationRepository workerApplicationRepository;
	private final WorkerApplicationEventRepository workerApplicationEventRepository;
	private final Duration verificationTokenTtl;
	private final String publicApiUrl;

	public RegistrationService(
			UserAccountRepository userAccountRepository,
			MunicipalityRepository municipalityRepository,
			EmailVerificationTokenRepository verificationTokenRepository,
			PasswordEncoder passwordEncoder,
			VerificationEmailSender emailSender,
			WardRepository wardRepository,
			WorkerApplicationRepository workerApplicationRepository,
			WorkerApplicationEventRepository workerApplicationEventRepository,
			@Value("${cleancity.identity.verification-token-ttl:30m}") Duration verificationTokenTtl,
			@Value("${cleancity.public-api-url}") String publicApiUrl) {
		this.userAccountRepository = userAccountRepository;
		this.municipalityRepository = municipalityRepository;
		this.verificationTokenRepository = verificationTokenRepository;
		this.passwordEncoder = passwordEncoder;
		this.emailSender = emailSender;
		this.wardRepository = wardRepository;
		this.workerApplicationRepository = workerApplicationRepository;
		this.workerApplicationEventRepository = workerApplicationEventRepository;
		this.verificationTokenTtl = verificationTokenTtl;
		this.publicApiUrl = publicApiUrl;
	}

	@Transactional
	public RegistrationAcceptedResponse registerCitizen(RegisterCitizenRequest request) {
		return register(
				request.name(),
				request.email(),
				request.password(),
				request.municipalityId(),
				null,
				null,
				Role.CITIZEN);
	}

	@Transactional
	public RegistrationAcceptedResponse registerWorker(RegisterWorkerRequest request) {
		return register(
				request.name(),
				request.email(),
				request.password(),
				request.municipalityId(),
				request.wardId(),
				request.reference(),
				Role.WORKER);
	}

	private RegistrationAcceptedResponse register(
			String name,
			String email,
			String password,
			Long municipalityId,
			Long wardId,
			String applicationReference,
			Role role) {
		if (!emailSender.isConfigured()) {
			throw new EmailDeliveryException("Email delivery is not configured.");
		}

		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new InvalidRegistrationException(
					"Password is too long for the configured password hasher.",
					"password");
		}

		String normalizedEmail = EmailAddress.normalize(email);
		if (normalizedEmail.endsWith("@cleancity.demo")) {
			return RegistrationAcceptedResponse.generic();
		}

		if (userAccountRepository.existsByEmailNormalized(normalizedEmail)) {
			return RegistrationAcceptedResponse.generic();
		}

		if (!municipalityRepository.existsById(municipalityId)) {
			throw new InvalidRegistrationException("Select an available municipality.", "municipalityId");
		}
		if (wardId != null && wardRepository.findByIdAndMunicipalityId(wardId, municipalityId).isEmpty()) {
			throw new InvalidRegistrationException("Select a ward in the chosen municipality.", "wardId");
		}

		UserAccount account = new UserAccount(
				UUID.randomUUID().toString(),
				email.trim(),
				normalizedEmail,
				passwordEncoder.encode(password),
				name.trim(),
				role,
				AccountStatus.PENDING_VERIFICATION,
				false,
				municipalityId,
				wardId);
		userAccountRepository.save(account);
		if (role == Role.WORKER) {
			WorkerApplication application = workerApplicationRepository.save(new WorkerApplication(
					UUID.randomUUID().toString(),
					account,
					applicationReference.trim()));
			workerApplicationEventRepository.save(new WorkerApplicationEvent(
					UUID.randomUUID().toString(),
					application.getId(),
					account.getId(),
					"SUBMITTED",
					null,
					WorkerApplicationStatus.PENDING_VERIFICATION,
					null));
		}

		String token = VerificationTokens.create();
		EmailVerificationToken verificationToken = new EmailVerificationToken(
				account,
				VerificationTokens.hash(token),
				Instant.now().plus(verificationTokenTtl));
		verificationTokenRepository.save(verificationToken);

		String verificationUrl = UriComponentsBuilder.fromUriString(publicApiUrl)
				.path("/api/auth/verify-email")
				.queryParam("token", token)
				.build()
				.encode()
				.toUriString();
		emailSender.sendVerificationEmail(account.getEmail(), account.getDisplayName(), verificationUrl);

		return RegistrationAcceptedResponse.generic();
	}

}
