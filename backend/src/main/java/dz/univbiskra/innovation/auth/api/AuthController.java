package dz.univbiskra.innovation.auth.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.AuthService;
import dz.univbiskra.innovation.auth.UserAccount;
import dz.univbiskra.innovation.auth.UserAccountRepository;
import dz.univbiskra.innovation.auth.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final AuthService authService;
	private final UserAccountRepository accounts;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final CsrfTokenRepository csrfTokenRepository;

	public AuthController(
			AuthService authService,
			UserAccountRepository accounts,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			CsrfTokenRepository csrfTokenRepository) {
		this.authService = authService;
		this.accounts = accounts;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.csrfTokenRepository = csrfTokenRepository;
	}

	@GetMapping("/csrf")
	public CsrfResponse csrf(CsrfToken csrfToken) {
		return new CsrfResponse(csrfToken.getToken());
	}

	@PostMapping("/register")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegistrationRequest request) {
		UserAccount account = authService.register(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response(account));
	}

	@PostMapping("/login")
	public AuthResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(
							request.email().trim(),
							request.password()));
		}
		catch (AuthenticationException exception) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials.");
		}

		if (servletRequest.getSession(false) != null) {
			servletRequest.changeSessionId();
		}
		csrfTokenRepository.saveToken(null, servletRequest, servletResponse);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, servletRequest, servletResponse);

		UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
		return new AuthResponse(principal.id(), principal.displayName(), principal.getUsername(), principal.role());
	}

	@GetMapping("/me")
	public AuthResponse currentUser(@AuthenticationPrincipal UserPrincipal principal) {
		UserAccount account = accounts.findById(principal.id())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is no longer available."));
		return response(account);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			Authentication authentication,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		csrfTokenRepository.saveToken(null, servletRequest, servletResponse);
		new SecurityContextLogoutHandler().logout(servletRequest, servletResponse, authentication);
		return ResponseEntity.noContent().build();
	}

	private AuthResponse response(UserAccount account) {
		return new AuthResponse(account.getId(), account.getDisplayName(), account.getEmail(), account.getRole());
	}
}
