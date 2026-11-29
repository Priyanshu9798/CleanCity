package com.cleancity.identity.api;

import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.UserAccountRepository;
import com.cleancity.identity.security.CleanCityUserDetails;

@Service
public class UserProfileService {

	private final UserAccountRepository userAccountRepository;
	private final PasswordEncoder passwordEncoder;
	private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

	public UserProfileService(
			UserAccountRepository userAccountRepository,
			PasswordEncoder passwordEncoder,
			FindByIndexNameSessionRepository<? extends Session> sessionRepository) {
		this.userAccountRepository = userAccountRepository;
		this.passwordEncoder = passwordEncoder;
		this.sessionRepository = sessionRepository;
	}

	@Transactional(readOnly = true)
	public SessionUserResponse getProfile(CleanCityUserDetails user) {
		return SessionUserResponse.from(findAccount(user.getId()));
	}

	@Transactional
	public SessionUserResponse updateProfile(CleanCityUserDetails user, UpdateProfileRequest request) {
		UserAccount account = findAccountForUpdate(user.getId());
		String name = request.name().trim();
		if (name.length() < 2 || name.length() > 120) {
			throw new ApiFieldValidationException("name", "Enter a name between 2 and 120 characters.");
		}

		String phone = request.phone() == null ? null : request.phone().trim();
		if (phone != null && phone.isEmpty()) {
			phone = null;
		}
		if (phone != null && !phone.matches("[0-9]{10}")) {
			throw new ApiFieldValidationException("phone", "Enter a valid 10-digit phone number.");
		}

		account.updateProfile(name, phone);
		return SessionUserResponse.from(account);
	}

	@Transactional
	public void changePassword(
			CleanCityUserDetails user,
			ChangePasswordRequest request,
			HttpServletRequest servletRequest) {
		HttpSession currentSession = servletRequest.getSession(false);
		if (currentSession == null) {
			throw new ApiConflictException("SESSION_REQUIRED", "A signed-in session is required.");
		}

		UserAccount account = findAccountForUpdate(user.getId());
		if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
			throw new ApiFieldValidationException("currentPassword", "Current password is incorrect.");
		}

		if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ApiFieldValidationException(
					"newPassword",
					"Password is too long for the configured password hasher.");
		}
		if (passwordEncoder.matches(request.newPassword(), account.getPasswordHash())) {
			throw new ApiFieldValidationException(
					"newPassword",
					"Choose a password different from your current password.");
		}

		String currentSessionId = currentSession.getId();
		account.updatePasswordHash(passwordEncoder.encode(request.newPassword()));
		sessionRepository.findByPrincipalName(user.getUsername()).keySet().stream()
				.filter(sessionId -> !sessionId.equals(currentSessionId))
				.forEach(sessionRepository::deleteById);
		servletRequest.changeSessionId();
	}

	private UserAccount findAccount(String id) {
		return userAccountRepository.findById(id)
				.orElseThrow(() -> new ApiNotFoundException("USER_NOT_FOUND", "User not found."));
	}

	private UserAccount findAccountForUpdate(String id) {
		return userAccountRepository.findForUpdateById(id)
				.orElseThrow(() -> new ApiNotFoundException("USER_NOT_FOUND", "User not found."));
	}
}
