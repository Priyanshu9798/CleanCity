package com.cleancity.identity.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
public class EmailDeliveryConfiguration {

	@Bean
	@ConditionalOnProperty(name = "cleancity.email.enabled", havingValue = "true")
	VerificationEmailSender smtpVerificationEmailSender(
			JavaMailSender mailSender,
			@Value("${cleancity.email.from}") String fromAddress) {
		return new SmtpVerificationEmailSender(mailSender, fromAddress);
	}

	@Bean
	@ConditionalOnProperty(name = "cleancity.email.enabled", havingValue = "false", matchIfMissing = true)
	VerificationEmailSender unavailableVerificationEmailSender() {
		return new VerificationEmailSender() {
			
			@Override
			public boolean isConfigured() {
				return false;
			}

			@Override
			public void sendVerificationEmail(String recipient, String displayName, String verificationUrl) {
				throw new EmailDeliveryException("Email delivery is not configured.");
			}

			@Override
			public void sendPasswordResetEmail(
					String recipient,
					String displayName,
					String resetUrl,
					java.time.Duration timeToLive) {
				throw new EmailDeliveryException("Email delivery is not configured.");
			}

			@Override
			public void sendAdminInvitationEmail(
					String recipient,
					String displayName,
					String invitationUrl,
					java.time.Duration invitationTtl) {
				throw new EmailDeliveryException("Email delivery is not configured.");
			}

			@Override
			public void sendPickupCollectionCodeEmail(
					String recipient,
					String displayName,
					String pickupId,
					String code,
					java.time.Duration timeToLive) {
				throw new CollectionCodeDeliveryException("Email delivery is not configured.", null);
			}
		};
	}
}
