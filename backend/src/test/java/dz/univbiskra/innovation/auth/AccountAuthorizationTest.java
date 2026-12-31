package dz.univbiskra.innovation.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AccountAuthorizationTest {

	private final AccountAuthorization authorization = new AccountAuthorization();

	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void usersCanAccessOnlyTheirOwnRecords() {
		UUID ownerId = UUID.randomUUID();
		UserPrincipal principal = new UserPrincipal(
				ownerId,
				"user@example.dz",
				"Example User",
				null,
				UserRole.USER,
				true);
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));

		assertTrue(authorization.canAccessOwnedResource(ownerId));
		assertFalse(authorization.canAccessOwnedResource(UUID.randomUUID()));
	}

	@Test
	void administratorsCanAccessOwnedRecords() {
		UserPrincipal principal = new UserPrincipal(
				UUID.randomUUID(),
				"admin@example.dz",
				"Example Admin",
				null,
				UserRole.ADMIN,
				true);
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));

		assertTrue(authorization.isAdministrator());
		assertTrue(authorization.canAccessOwnedResource(UUID.randomUUID()));
	}
}
