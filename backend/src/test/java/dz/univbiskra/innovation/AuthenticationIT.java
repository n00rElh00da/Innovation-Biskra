package dz.univbiskra.innovation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import dz.univbiskra.innovation.auth.UserAccount;
import dz.univbiskra.innovation.auth.UserAccountRepository;
import dz.univbiskra.innovation.auth.UserRole;
import java.net.CookieManager;
import java.net.CookiePolicy;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticationIT {

	@LocalServerPort
	private int port;

	@Autowired
	private UserAccountRepository accounts;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	private HttpClient client;

	@BeforeEach
	void createClient() {
		client = HttpClient.newBuilder()
				.cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
				.build();
	}

	@Test
	void registrationCreatesActiveUserAndCannotAssignAdminRole() throws Exception {
		String email = "New.User+" + UUID.randomUUID() + "@example.dz";
		String password = "correct-horse-27";
		String csrf = csrfToken();
		String body = objectMapper.writeValueAsString(new RegistrationBody(
				"Ada",
				"Lovelace",
				email,
				password,
				"ADMIN"));

		HttpResponse<String> response = send(
				"POST",
				"/api/v1/auth/register",
				body,
				csrf);

		assertEquals(201, response.statusCode());
		JsonNode json = objectMapper.readTree(response.body());
		assertEquals("USER", json.get("role").asText());

		UserAccount account = accounts.findByEmailIgnoreCase(email).orElseThrow();
		assertTrue(account.isActive());
		assertEquals(UserRole.USER, account.getRole());
		assertNotEquals(password, account.getPasswordHash());
		assertTrue(passwordEncoder.matches(password, account.getPasswordHash()));
	}

	@Test
	void loginCreatesRotatedServerSessionAndReturnsCurrentAccount() throws Exception {
		String email = "login." + UUID.randomUUID() + "@example.dz";
		String password = "correct-horse-27";
		accounts.save(new UserAccount(
				UUID.randomUUID(),
				email,
				"Login User",
				passwordEncoder.encode(password),
				UserRole.USER,
				true));

		String csrf = csrfToken();
		String anonymousSessionId = sessionIdFromCookieJar();
		String body = objectMapper.writeValueAsString(new LoginBody(email, password));
		HttpResponse<String> login = send("POST", "/api/v1/auth/login", body, csrf);

		assertEquals(200, login.statusCode());
		assertEquals("USER", objectMapper.readTree(login.body()).get("role").asText());
		String authenticatedSessionId = sessionIdFromCookieJar();
		assertNotNull(authenticatedSessionId);
		if (anonymousSessionId != null) {
			assertNotEquals(anonymousSessionId, authenticatedSessionId);
		}

		HttpResponse<String> current = send("GET", "/api/v1/auth/me", null, null);
		assertEquals(200, current.statusCode());
		assertEquals(email, objectMapper.readTree(current.body()).get("email").asText());
	}

	@Test
	void profileCanBeReadAndUpdatedOnlyForTheAuthenticatedAccount() throws Exception {
		String email = "profile." + UUID.randomUUID() + "@example.dz";
		String password = "correct-horse-27";
		HttpResponse<String> registration = send(
				"POST",
				"/api/v1/auth/register",
				objectMapper.writeValueAsString(new ProfileRegistrationBody(
						"Ada", "Lovelace", email, password, "555123", "Student")),
				csrfToken());
		assertEquals(201, registration.statusCode());

		assertEquals(200, send(
				"POST",
				"/api/v1/auth/login",
				objectMapper.writeValueAsString(new LoginBody(email, password)),
				csrfToken()).statusCode());
		JsonNode profile = objectMapper.readTree(send("GET", "/api/v1/profile", null, null).body());
		assertEquals("Ada", profile.get("firstName").asText());

		HttpResponse<String> updated = send(
				"PUT",
				"/api/v1/profile",
				objectMapper.writeValueAsString(Map.of(
						"firstName", "Grace",
						"lastName", "Hopper",
						"phone", "555999",
						"status", "Researcher")),
				csrfToken());
		assertEquals(200, updated.statusCode());
		assertEquals("Grace", objectMapper.readTree(updated.body()).get("firstName").asText());
		assertEquals(
				"Grace Hopper",
				objectMapper.readTree(send("GET", "/api/v1/auth/me", null, null).body()).get("name").asText());
	}

	@Test
	void stateChangingRequestsRequireCsrfAndApiRoutesRequireAuthentication() throws Exception {
		HttpResponse<String> missingCsrf = send(
				"POST",
				"/api/v1/auth/login",
				"{\"email\":\"nobody@example.dz\",\"password\":\"not-a-real-password\"}",
				null);
		assertEquals(403, missingCsrf.statusCode());

		HttpClient anonymousClient = newClient();
		HttpResponse<String> protectedRoute = send(
				anonymousClient,
				"GET",
				"/api/v1/projects",
				null,
				null);
		assertEquals(401, protectedRoute.statusCode());
		assertTrue(protectedRoute.headers().firstValue("Content-Type").orElse("")
				.startsWith("application/problem+json"));
	}

	@Test
	void invalidCredentialsReturnAGenericUnauthorizedResponse() throws Exception {
		String csrf = csrfToken();
		String email = "unknown." + UUID.randomUUID() + "@example.dz";
		String body = objectMapper.writeValueAsString(new LoginBody(email, "not-a-real-password"));

		HttpResponse<String> response = send("POST", "/api/v1/auth/login", body, csrf);

		assertEquals(401, response.statusCode());
		assertFalse(response.body().contains(email));
		assertFalse(response.body().contains("not-a-real-password"));
	}

	@Test
	void logoutInvalidatesTheServerSideSession() throws Exception {
		String email = "logout." + UUID.randomUUID() + "@example.dz";
		String password = "correct-horse-27";
		accounts.save(new UserAccount(
				UUID.randomUUID(),
				email,
				"Logout User",
				passwordEncoder.encode(password),
				UserRole.USER,
				true));

		String loginCsrf = csrfToken();
		String loginBody = objectMapper.writeValueAsString(new LoginBody(email, password));
		assertEquals(200, send("POST", "/api/v1/auth/login", loginBody, loginCsrf).statusCode());
		String logoutCsrf = csrfToken();

		assertEquals(204, send("POST", "/api/v1/auth/logout", null, logoutCsrf).statusCode());
		assertEquals(401, send("GET", "/api/v1/auth/me", null, null).statusCode());
	}

	@Test
	void corsAllowsOnlyConfiguredOrigins() throws Exception {
		HttpResponse<String> allowed = preflight("http://localhost:3000");
		assertEquals(200, allowed.statusCode());
		assertEquals(
				"http://localhost:3000",
				allowed.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
		assertEquals("true", allowed.headers().firstValue("Access-Control-Allow-Credentials").orElseThrow());

		HttpResponse<String> rejected = preflight("https://untrusted.example");
		assertEquals(403, rejected.statusCode());
		assertTrue(rejected.headers().firstValue("Access-Control-Allow-Origin").isEmpty());
	}

	private String csrfToken() throws Exception {
		HttpResponse<String> response = send("GET", "/api/v1/auth/csrf", null, null);
		assertEquals(200, response.statusCode());
		String token = objectMapper.readTree(response.body()).get("token").asText();
		assertFalse(token.isBlank());
		return token;
	}

	private HttpResponse<String> send(String method, String path, String body, String csrf) throws Exception {
		return send(client, method, path, body, csrf);
	}

	private HttpResponse<String> send(
			HttpClient httpClient,
			String method,
			String path,
			String body,
			String csrf) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + path))
				.header("Accept", "application/json");
		if (body == null) {
			request.method(method, HttpRequest.BodyPublishers.noBody());
		}
		else {
			request.header("Content-Type", "application/json")
					.method(method, HttpRequest.BodyPublishers.ofString(body));
		}
		if (csrf != null) {
			request.header("X-CSRF-TOKEN", csrf);
		}
		return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}

	private String sessionIdFromCookieJar() {
		return client.cookieHandler()
				.filter(CookieManager.class::isInstance)
				.map(CookieManager.class::cast)
				.flatMap(manager -> manager.getCookieStore().getCookies().stream()
						.filter(cookie -> cookie.getName().equals("INNOVATION_SESSION"))
						.map(java.net.HttpCookie::getValue)
						.findFirst())
				.orElse(null);
	}

	private HttpClient newClient() {
		return HttpClient.newBuilder()
				.cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
				.build();
	}

	private HttpResponse<String> preflight(String origin) throws Exception {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + "/api/v1/auth/me"))
				.header("Origin", origin)
				.header("Access-Control-Request-Method", "GET")
				.header("Access-Control-Request-Headers", "x-csrf-token")
				.method("OPTIONS", HttpRequest.BodyPublishers.noBody())
				.build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private record RegistrationBody(String firstName, String lastName, String email, String password, String role) {
	}

	private record ProfileRegistrationBody(
			String firstName, String lastName, String email, String password, String phone, String status) {
	}

	private record LoginBody(String email, String password) {
	}
}
