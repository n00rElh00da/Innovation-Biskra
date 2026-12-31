package dz.univbiskra.innovation.auth;

import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.api.RegistrationRequest;

@Service
public class AuthService {

	private final UserAccountRepository accounts;
	private final PasswordEncoder passwordEncoder;

	public AuthService(UserAccountRepository accounts, PasswordEncoder passwordEncoder) {
		this.accounts = accounts;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public UserAccount register(RegistrationRequest request) {
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		if (accounts.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already exists for this email.");
		}

		String firstName = request.firstName().trim();
		String lastName = request.lastName().trim();
		String displayName = (firstName + " " + lastName).trim();
		UserAccount account = new UserAccount(
				UUID.randomUUID(),
				normalizedEmail,
				displayName,
				passwordEncoder.encode(request.password()),
				UserRole.USER,
				true);
		account.updateProfile(
				firstName,
				lastName,
				trimToNull(request.phone()),
				trimToNull(request.status()),
				trimToNull(request.level()),
				trimToNull(request.faculty()),
				trimToNull(request.department()),
				trimToNull(request.speciality()),
				trimToNull(request.laboratory()));
		return accounts.save(account);
	}

	private String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
