package com.cleancity.identity.email;

import java.time.Duration;

public interface VerificationEmailSender {

	boolean isConfigured();

	void sendVerificationEmail(String recipient, String displayName, String verificationUrl);

	void sendPasswordResetEmail(String recipient, String displayName, String resetUrl, Duration timeToLive);

	void sendAdminInvitationEmail(
			String recipient,
			String displayName,
			String invitationUrl,
			Duration timeToLive);

	void sendPickupCollectionCodeEmail(
			String recipient,
			String displayName,
			String pickupId,
			String code,
			Duration timeToLive);
}
