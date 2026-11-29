package com.cleancity.identity.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.repository.UserAccountRepository;

class CleanCityUserDetailsServiceTests {

	private final UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
	private final CleanCityUserDetailsService service = new CleanCityUserDetailsService(userAccountRepository);

	@Test
	void lookupTrimsAndNormalizesEmailBeforeRepositoryQuery() {
		UserAccount account = new UserAccount(
				"user-1",
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}test-hash",
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L);
		when(userAccountRepository.findByEmailNormalized("citizen@example.com"))
				.thenReturn(Optional.of(account));

		CleanCityUserDetails user = (CleanCityUserDetails) service.loadUserByUsername(" Citizen@Example.COM ");

		assertEquals("citizen@example.com", user.getUsername());
		assertEquals("ROLE_CITIZEN", user.getAuthorities().iterator().next().getAuthority());
	}

	@Test
	void unknownEmailFailsAuthenticationLookup() {
		when(userAccountRepository.findByEmailNormalized("missing@example.com"))
				.thenReturn(Optional.empty());

		assertThrows(
				UsernameNotFoundException.class,
				() -> service.loadUserByUsername("missing@example.com"));
	}
}
