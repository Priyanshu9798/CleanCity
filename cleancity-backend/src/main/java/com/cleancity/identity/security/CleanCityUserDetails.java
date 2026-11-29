package com.cleancity.identity.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;

public class CleanCityUserDetails implements UserDetails, CredentialsContainer {

	private final String id;
	private final String email;
	private String passwordHash;
	private final String displayName;
	private final String phoneNumber;
	private final Role role;
	private final AccountStatus accountStatus;
	private final boolean emailVerified;
	private final Long municipalityId;
	private final Long wardId;

	public CleanCityUserDetails(UserAccount account) {
		this.id = account.getId();
		this.email = account.getEmail();
		this.passwordHash = account.getPasswordHash();
		this.displayName = account.getDisplayName();
		this.phoneNumber = account.getPhoneNumber();
		this.role = account.getRole();
		this.accountStatus = account.getAccountStatus();
		this.emailVerified = account.isEmailVerified();
		this.municipalityId = account.getMunicipalityId();
		this.wardId = account.getWardId();
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public boolean isAccountNonExpired() {
		return accountStatus != AccountStatus.DELETED;
	}

	@Override
	public boolean isAccountNonLocked() {
		return accountStatus != AccountStatus.SUSPENDED;
	}

	@Override
	public boolean isCredentialsNonExpired() {
		return true;
	}

	@Override
	public boolean isEnabled() {
		return emailVerified && (accountStatus == AccountStatus.ACTIVE
				|| (role == Role.WORKER && accountStatus == AccountStatus.PENDING_APPROVAL));
	}

	@Override
	public void eraseCredentials() {
		passwordHash = null;
	}

	public String getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public Role getRole() {
		return role;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public Long getWardId() {
		return wardId;
	}

	public boolean isActiveWorker() {
		return role == Role.WORKER && accountStatus == AccountStatus.ACTIVE && emailVerified;
	}
}
