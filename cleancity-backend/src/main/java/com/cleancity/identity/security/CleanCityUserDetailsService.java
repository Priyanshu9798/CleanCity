package com.cleancity.identity.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cleancity.identity.EmailAddress;
import com.cleancity.identity.repository.UserAccountRepository;

@Service
public class CleanCityUserDetailsService implements UserDetailsService {

	private final UserAccountRepository userAccountRepository;

	public CleanCityUserDetailsService(UserAccountRepository userAccountRepository) {
		this.userAccountRepository = userAccountRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		String normalizedEmail = EmailAddress.normalize(username);
		return userAccountRepository.findByEmailNormalized(normalizedEmail)
				.map(CleanCityUserDetails::new)
				.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
	}
}
