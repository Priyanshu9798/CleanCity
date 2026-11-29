package com.cleancity.identity.api;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.identity.EmailAddress;
import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.identity.email.VerificationEmailSender;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.PasswordResetToken;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.PasswordResetTokenRepository;
import com.cleancity.identity.repository.UserAccountRepository;

@Service
public class PasswordResetService {
	private final PasswordResetTokenRepository tokenRepository;
	private final UserAccountRepository userAccountRepository;
	private final PasswordEncoder passwordEncoder;
	private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;
	private final VerificationEmailSender emailSender;
	private final Duration resetTokenTtl;
	private final String publicApiUrl;

	public PasswordResetService(
			PasswordResetTokenRepository tokenRepository,
			UserAccountRepository userAccountRepository,
			PasswordEncoder passwordEncoder,
			FindByIndexNameSessionRepository<? extends Session> sessionRepository,
			VerificationEmailSender emailSender,
			@Value("${cleancity.identity.password-reset-token-ttl:30m}") Duration resetTokenTtl,
			@Value("${cleancity.frontend-origin}") String publicApiUrl) {
		this.tokenRepository = tokenRepository;
		this.userAccountRepository = userAccountRepository;
		this.passwordEncoder = passwordEncoder;
		this.sessionRepository = sessionRepository;
		this.emailSender = emailSender;
		this.resetTokenTtl = resetTokenTtl;
		this.publicApiUrl = publicApiUrl;
	}

	@Transactional
	public RegistrationAcceptedResponse forgot(ForgotPasswordRequest request) {
		if (!emailSender.isConfigured()) throw new EmailDeliveryException("Email delivery is not configured.");
		UserAccount account = userAccountRepository
				.findByEmailNormalized(EmailAddress.normalize(request.email()))
				.orElse(null);
		if (account == null || !account.isEmailVerified() || account.getAccountStatus() != AccountStatus.ACTIVE) {
			return RegistrationAcceptedResponse.generic();
		}
		Instant now = Instant.now();
		tokenRepository.invalidateUnusedByUserId(account.getId(), now);
		String rawToken = VerificationTokens.create();
		tokenRepository.save(new PasswordResetToken(account, VerificationTokens.hash(rawToken), now.plus(resetTokenTtl)));
		String resetUrl = publicApiUrl.replaceAll("/$", "") + "/#ResetPassword/" + rawToken;
		emailSender.sendPasswordResetEmail(account.getEmail(), account.getDisplayName(), resetUrl, resetTokenTtl);
		return RegistrationAcceptedResponse.generic();
	}

	@Transactional
	public void reset(ResetPasswordRequest request) {
		String hash = VerificationTokens.hash(request.token());
		PasswordResetToken token = tokenRepository.findByTokenHashForUpdate(hash)
				.orElseThrow(() -> new ApiConflictException("INVALID_RESET_TOKEN", "Reset link is invalid or has expired."));
		Instant now = Instant.now();
		if (token.getConsumedAt() != null || !token.getExpiresAt().isAfter(now)) {
			throw new ApiConflictException("INVALID_RESET_TOKEN", "Reset link is invalid or has expired.");
		}
		if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ApiFieldValidationException("newPassword", "Password is too long for the configured password hasher.");
		}
		UserAccount account = token.getUser();
		if (passwordEncoder.matches(request.newPassword(), account.getPasswordHash())) {
			throw new ApiFieldValidationException("newPassword", "Choose a password different from your current password.");
		}
		account.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
		token.consume(now);
		sessionRepository.findByPrincipalName(account.getEmailNormalized()).keySet().forEach(sessionRepository::deleteById);
		tokenRepository.invalidateUnusedByUserId(account.getId(), now);
	}
}
