package dz.univbiskra.innovation.profile;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.UserAccount;
import dz.univbiskra.innovation.auth.UserAccountRepository;
import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.profile.api.ProfileResponse;
import dz.univbiskra.innovation.profile.api.ProfileUpdateRequest;

@Service
public class ProfileService {

	private final UserAccountRepository accounts;

	public ProfileService(UserAccountRepository accounts) {
		this.accounts = accounts;
	}

	@Transactional(readOnly = true)
	public ProfileResponse get(UserPrincipal actor) {
		return response(account(actor.id()));
	}

	@Transactional
	public ProfileResponse update(ProfileUpdateRequest request, UserPrincipal actor) {
		UserAccount account = account(actor.id());
		account.updateProfile(
				request.firstName().trim(),
				request.lastName().trim(),
				trimToNull(request.phone()),
				trimToNull(request.status()),
				trimToNull(request.level()),
				trimToNull(request.faculty()),
				trimToNull(request.department()),
				trimToNull(request.speciality()),
				trimToNull(request.laboratory()));
		return response(accounts.save(account));
	}

	private UserAccount account(UUID id) {
		return accounts.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
	}

	private ProfileResponse response(UserAccount account) {
		return new ProfileResponse(
				account.getId(),
				account.getEmail(),
				value(account.getFirstName()),
				value(account.getLastName()),
				value(account.getPhone()),
				value(account.getStatus()),
				value(account.getLevel()),
				value(account.getFaculty()),
				value(account.getDepartment()),
				value(account.getSpeciality()),
				value(account.getLaboratory()));
	}

	private String value(String value) {
		return value == null ? "" : value;
	}

	private String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
