package dz.univbiskra.innovation.profile.api;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.profile.ProfileService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

	private final ProfileService profiles;

	public ProfileController(ProfileService profiles) {
		this.profiles = profiles;
	}

	@GetMapping
	public ProfileResponse get(@AuthenticationPrincipal UserPrincipal actor) {
		return profiles.get(actor);
	}

	@PutMapping
	public ProfileResponse update(
			@Valid @RequestBody ProfileUpdateRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return profiles.update(request, actor);
	}
}
