package dz.univbiskra.innovation.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService implements UserDetailsService {

	private final UserAccountRepository accounts;

	public AccountUserDetailsService(UserAccountRepository accounts) {
		this.accounts = accounts;
	}

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		return accounts.findByEmailIgnoreCase(email.trim())
				.map(UserPrincipal::new)
				.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
	}
}
