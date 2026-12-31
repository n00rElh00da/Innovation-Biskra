package dz.univbiskra.innovation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DomainApiIT {

	@LocalServerPort
	private int port;

	@Autowired
	private UserAccountRepository accounts;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void projectOwnershipAndAdminReviewAreEnforcedByTheServer() throws Exception {
		Actor owner = actor(UserRole.USER);
		Actor other = actor(UserRole.USER);
		Actor admin = actor(UserRole.ADMIN);

		HttpResponse<String> created = owner.request("POST", "/api/v1/projects", projectBody(
				"Owner project",
				"Detailed description long enough to satisfy project validation.",
				admin.id().toString()));
		assertEquals(201, created.statusCode());
		JsonNode project = json(created);
		String projectId = project.get("id").asText();
		assertEquals(owner.id().toString(), project.get("ownerId").asText());
		assertEquals("Draft", project.get("validation").asText());

		assertEquals(404, other.request("GET", "/api/v1/projects/" + projectId, null).statusCode());
		assertEquals(200, owner.request("POST", "/api/v1/projects/" + projectId + "/submit", "{}").statusCode());
		assertEquals(403, owner.request(
				"POST",
				"/api/v1/projects/" + projectId + "/reviews",
				"{\"decision\":\"Approved\"}").statusCode());

		HttpResponse<String> reviewed = admin.request(
				"POST",
				"/api/v1/projects/" + projectId + "/reviews",
				"{\"decision\":\"Approved\",\"adminId\":\"" + owner.id() + "\"}");
		assertEquals(200, reviewed.statusCode());
		JsonNode history = json(reviewed).get("history");
		assertEquals(1, history.size());
		assertEquals(admin.id().toString(), history.get(0).get("adminId").asText());
		assertEquals("Approved", json(reviewed).get("validation").asText());
		assertEquals(1, json(owner.request("GET", "/api/v1/projects", null)).size());
		assertEquals(0, json(other.request("GET", "/api/v1/projects", null)).size());
		assertEquals(1, json(admin.request("GET", "/api/v1/projects", null)).size());
	}

	@Test
	void patentAndStartupRecordsAreScopedAndUseServerReviewIdentity() throws Exception {
		Actor owner = actor(UserRole.USER);
		Actor other = actor(UserRole.USER);
		Actor admin = actor(UserRole.ADMIN);

		HttpResponse<String> patent = owner.request("POST", "/api/v1/patents", recordBody(
				"Confidential patent",
				"DZ-2026-99",
				"In Preparation",
				Map.of("inventors", "External collaborator")));
		assertEquals(201, patent.statusCode());
		String patentId = json(patent).get("id").asText();
		assertEquals(owner.id().toString(), json(patent).get("ownerId").asText());
		assertEquals(1, json(owner.request("GET", "/api/v1/patents", null)).size());
		assertEquals(0, json(other.request("GET", "/api/v1/patents", null)).size());

		assertEquals(200, owner.request("POST", "/api/v1/patents/" + patentId + "/submit", "{}").statusCode());
		HttpResponse<String> rejected = admin.request(
				"POST",
				"/api/v1/patents/" + patentId + "/reviews",
				"{\"decision\":\"Rejected\",\"reason\":\"Add supporting evidence.\"}");
		assertEquals(200, rejected.statusCode());
		assertEquals(admin.id().toString(), json(rejected).get("history").get(0).get("adminId").asText());

		HttpResponse<String> startup = owner.request(
				"POST",
				"/api/v1/startups",
				recordBody("Test startup", "AgriTech", "SARL", Map.of("products", "Irrigation sensors")));
		assertEquals(201, startup.statusCode());
		assertEquals(1, json(owner.request("GET", "/api/v1/startups", null)).size());
		assertEquals(0, json(other.request("GET", "/api/v1/startups", null)).size());
	}

	@Test
	void dashboardsAndExportsRespectTheAuthenticatedDataScope() throws Exception {
		Actor owner = actor(UserRole.USER);
		Actor other = actor(UserRole.USER);
		Actor admin = actor(UserRole.ADMIN);

		assertEquals(201, owner.request("POST", "/api/v1/projects", projectBody(
				"=Spreadsheet formula",
				"Description contains more than twenty characters.",
				null)).statusCode());
		assertEquals(201, other.request("POST", "/api/v1/projects", projectBody(
				"Other user's private project",
				"Description contains more than twenty characters.",
				null)).statusCode());

		JsonNode ownerDashboard = json(owner.request("GET", "/api/v1/dashboard/me", null));
		assertEquals(1, ownerDashboard.get("projects").get("total").asLong());
		assertEquals(0, ownerDashboard.get("projects").get("pending").asLong());
		assertEquals(403, owner.request("GET", "/api/v1/dashboard/admin", null).statusCode());

		HttpResponse<String> csv = owner.request("GET", "/api/v1/exports/projects.csv", null);
		assertEquals(200, csv.statusCode());
		assertTrue(csv.body().contains("'=Spreadsheet formula"));
		assertFalse(csv.body().contains("Other user's private project"));

		JsonNode institution = json(admin.request("GET", "/api/v1/dashboard/admin", null));
		assertTrue(institution.get("projects").get("total").asLong() >= 2);
		assertTrue(institution.get("inventors").asLong() >= 2);
		assertTrue(admin.request("GET", "/api/v1/exports/patents.csv", null).body().contains("reference"));
		assertTrue(admin.request("GET", "/api/v1/exports/startups.csv", null).body().contains("reference"));
	}

	private Actor actor(UserRole role) throws Exception {
		UUID id = UUID.randomUUID();
		String email = role.name().toLowerCase() + "." + id + "@example.dz";
		String password = "correct-horse-27";
		accounts.save(new UserAccount(id, email, "Test " + role.name(), passwordEncoder.encode(password), role, true));
		Actor actor = new Actor(id, HttpClient.newBuilder()
				.cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
				.build());
		HttpResponse<String> csrf = actor.request("GET", "/api/v1/auth/csrf", null);
		String token = json(csrf).get("token").asText();
		HttpRequest login = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + "/api/v1/auth/login"))
				.header("Content-Type", "application/json")
				.header("X-CSRF-TOKEN", token)
				.POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(
						Map.of("email", email, "password", password))))
				.build();
		assertEquals(200, actor.client().send(login, HttpResponse.BodyHandlers.ofString()).statusCode());
		return actor;
	}

	private Map<String, Object> projectBody(String title, String description, String spoofOwnerId) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("title", title);
		body.put("description", description);
		body.put("objectives", "Provide an efficient solution.");
		body.put("domain", "AgriTech");
		body.put("faculty", "Science and Technology");
		body.put("progress", "Idea");
		body.put("type", "Prototype");
		body.put("date", "2026-12-31");
		body.put("team", new Object[] { Map.of("name", "External collaborator", "role", "Engineer") });
		body.put("files", new Object[0]);
		if (spoofOwnerId != null) {
			body.put("ownerId", spoofOwnerId);
		}
		return body;
	}

	private Map<String, Object> recordBody(
			String title,
			String ref,
			String status,
			Map<String, String> details) {
		return Map.of(
				"title", title,
				"ref", ref,
				"status", status,
				"details", details,
				"files", new Object[0]);
	}

	private JsonNode json(HttpResponse<String> response) throws Exception {
		return objectMapper.readTree(response.body());
	}

	private final class Actor {

		private final UUID id;
		private final HttpClient client;

		private Actor(UUID id, HttpClient client) {
			this.id = id;
			this.client = client;
		}

		private UUID id() {
			return id;
		}

		private HttpClient client() {
			return client;
		}

		private HttpResponse<String> request(String method, String path, Object body) throws Exception {
			String csrfToken = null;
			if (!method.equals("GET")) {
				HttpResponse<String> csrf = send("GET", "/api/v1/auth/csrf", null, null);
				csrfToken = json(csrf).get("token").asText();
			}
			String requestBody = body == null ? null
					: body instanceof String text ? text : objectMapper.writeValueAsString(body);
			return send(method, path, requestBody, csrfToken);
		}

		private HttpResponse<String> send(String method, String path, String body, String csrf) throws Exception {
			HttpRequest.Builder request = HttpRequest.newBuilder()
					.uri(URI.create("http://127.0.0.1:" + port + path))
					.header("Accept", path.endsWith(".csv") ? "text/csv" : "application/json");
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
			return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
		}
	}
}
