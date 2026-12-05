package com.cleancity.identity.email;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

final class SmtpVerificationEmailSender implements VerificationEmailSender {

	private static final Logger log = LoggerFactory.getLogger(SmtpVerificationEmailSender.class);

	private final JavaMailSender mailSender;
	private final String fromAddress;

	SmtpVerificationEmailSender(JavaMailSender mailSender, String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	@Override
	public boolean isConfigured() {
		return true;
	}

	@Override
	public void sendVerificationEmail(String recipient, String displayName, String verificationUrl) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(recipient);
		message.setSubject("Verify your CleanCity account");
		message.setText("""
				Hello %s,

				Please verify your CleanCity account using the link below. The link expires in 30 minutes and can be used once.

				%s

				If you did not request this account, you can ignore this message.
				""".formatted(displayName, verificationUrl));

		try {
			mailSender.send(message);
		} catch (MailException exception) {
			log.warn("SMTP email delivery failed (exception types: {})", exceptionTypes(exception));
			throw new EmailDeliveryException("Verification email could not be delivered.", exception);
		}
	}

	@Override
	public void sendPasswordResetEmail(
				String recipient,
				String displayName,
				String resetUrl,
				Duration timeToLive) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(recipient);
		message.setSubject("Reset your CleanCity password");
		message.setText("""
					Hello %s,

					Use the one-time link below to reset your CleanCity password. The link expires in %d minutes.

					%s

					If you did not request a password reset, ignore this message and do not share the link.
					""".formatted(displayName, Math.max(1, timeToLive.toMinutes()), resetUrl));

		try {
			mailSender.send(message);
		} catch (MailException exception) {
			log.warn("SMTP email delivery failed (exception types: {})", exceptionTypes(exception));
			throw new EmailDeliveryException("Password reset email could not be delivered.", exception);
		}
	}

	@Override
	public void sendAdminInvitationEmail(
			String recipient,
			String displayName,
			String invitationUrl,
			Duration timeToLive) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(recipient);
		message.setSubject("CleanCity administrator invitation");
		message.setText("""
				Hello %s,

				You were invited to administer CleanCity. Use the one-time link below to set your password and activate your account. The link expires in %d hours.

				%s

				If you were not expecting this invitation, contact your CleanCity administrator and ignore this message.
				""".formatted(displayName, Math.max(1, timeToLive.toHours()), invitationUrl));

		try {
			mailSender.send(message);
		} catch (MailException exception) {
			log.warn("SMTP email delivery failed (exception types: {})", exceptionTypes(exception));
			throw new EmailDeliveryException("Administrator invitation could not be delivered.", exception);
		}
	}

	@Override
	public void sendPickupCollectionCodeEmail(
			String recipient,
			String displayName,
			String pickupId,
			String code,
			Duration timeToLive) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(recipient);
		message.setSubject("CleanCity pickup collection verification");
		message.setText("""
				Hello %s,

				Your CleanCity worker is ready to complete pickup %s. Share this one-time code with the worker only when the collection is complete:

				%s

				The code expires in %d minutes. CleanCity staff will never ask you to share it by phone or in another message.
				""".formatted(
				displayName,
				pickupId,
				code,
				Math.max(1, timeToLive.toMinutes())));

		try {
			mailSender.send(message);
		} catch (MailException exception) {
			log.warn("SMTP email delivery failed (exception types: {})", exceptionTypes(exception));
			throw new CollectionCodeDeliveryException("Pickup collection code could not be delivered.", exception);
		}
	}

	/** Only log exception class names, never SMTP credentials, message, or recipient. */
	private static String exceptionTypes(Throwable error) {
		StringBuilder types = new StringBuilder();
		Throwable current = error;
		for (int depth = 0; current != null && depth < 6; depth++) {
			if (types.length() > 0) {
				types.append(" -> ");
			}
			types.append(current.getClass().getSimpleName());
			current = current.getCause();
		}
		return types.toString();
	}
}
