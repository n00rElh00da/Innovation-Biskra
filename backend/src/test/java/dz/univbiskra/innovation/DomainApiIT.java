package dz.univbiskra.innovation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import dz.univbiskra.innovation.auth.UserAccount;
import dz.univbiskra.innovation.auth.UserAccountRepository;
import dz.univbiskra.innovation.auth.UserRole;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DomainApiIT {

	private static final Path STORAGE_ROOT = Path.of(
			System.getProperty("java.io.tmpdir"),
			"innovation-api-tests-" + UUID.randomUUID());

	@LocalServerPort
	private int port;

	@Autowired
	private UserAccountRepository accounts;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@DynamicPropertySource
	static void configureStorage(DynamicPropertyRegistry registry) {
		registry.add("app.storage.root", STORAGE_ROOT::toString);
	}

	@AfterAll
	static void removeTestFiles() throws Exception {
		if (!java.nio.file.Files.exists(STORAGE_ROOT)) {
			return;
		}
		try (var paths = java.nio.file.Files.walk(STORAGE_ROOT)) {
			for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
				java.nio.file.Files.deleteIfExists(path);
			}
		}
	}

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
		assertEquals(1, ownerDashboard.get("projects").get("draft").asLong());
		assertEquals(0, ownerDashboard.get("projects").get("pending").asLong());
		assertFalse(ownerDashboard.has("activeUsers"));
		assertEquals(403, owner.request("GET", "/api/v1/dashboard/admin", null).statusCode());

		HttpResponse<String> csv = owner.request("GET", "/api/v1/exports/projects.csv", null);
		assertEquals(200, csv.statusCode());
		assertTrue(csv.body().contains("'=Spreadsheet formula"));
		assertFalse(csv.body().contains("Other user's private project"));

		JsonNode institution = json(admin.request("GET", "/api/v1/dashboard/admin", null));
		assertTrue(institution.get("projects").get("total").asLong() >= 2);
		assertTrue(institution.get("activeUsers").asLong() >= 2);
		assertFalse(institution.has("inventors"));
		assertTrue(admin.request("GET", "/api/v1/exports/patents.csv", null).body().contains("reference"));
		assertTrue(admin.request("GET", "/api/v1/exports/startups.csv", null).body().contains("reference"));
	}

	@Test
	void dashboardMetricsIncludeCompleteStatusesAndUsePreciseInstitutionDefinitions() throws Exception {
		Actor owner = actor(UserRole.USER);
		Actor admin = actor(UserRole.ADMIN);
		JsonNode baseline = json(admin.request("GET", "/api/v1/dashboard/admin", null));
		long activeUsersBefore = baseline.get("activeUsers").asLong();

		UUID inactiveId = UUID.randomUUID();
		accounts.save(new UserAccount(
				inactiveId,
				"inactive." + inactiveId + "@example.dz",
				"Inactive user",
				passwordEncoder.encode("correct-horse-27"),
				UserRole.USER,
				false));

		owner.request("POST", "/api/v1/projects", projectBody(
				"Draft metric project", "A sufficiently detailed draft project description.", null));
		String pendingProjectId = json(owner.request(
				"POST",
				"/api/v1/projects",
				projectBody("Pending metric project", "A sufficiently detailed pending project description.", null)))
				.get("id").asText();
		String approvedProjectId = json(owner.request(
				"POST",
				"/api/v1/projects",
				projectBody("Approved metric project", "A sufficiently detailed approved project description.", null)))
				.get("id").asText();
		String rejectedProjectId = json(owner.request(
				"POST",
				"/api/v1/projects",
				projectBody("Rejected metric project", "A sufficiently detailed rejected project description.", null)))
				.get("id").asText();

		assertEquals(200, owner.request(
				"POST", "/api/v1/projects/" + pendingProjectId + "/submit", Map.of()).statusCode());
		assertEquals(200, owner.request(
				"POST", "/api/v1/projects/" + approvedProjectId + "/submit", Map.of()).statusCode());
		assertEquals(200, owner.request(
				"POST", "/api/v1/projects/" + rejectedProjectId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/projects/" + approvedProjectId + "/reviews",
				Map.of("decision", "Approved")).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/projects/" + rejectedProjectId + "/reviews",
				Map.of("decision", "Rejected", "reason", "Needs revision.")).statusCode());

		String pendingPatentId = json(owner.request(
				"POST",
				"/api/v1/patents",
				recordBody("Filed metric patent", "DZ-FILED", "Filed", Map.of()))).get("id").asText();
		String grantedPatentId = json(owner.request(
				"POST",
				"/api/v1/patents",
				recordBody("Granted metric patent", "DZ-GRANTED", "Granted", Map.of()))).get("id").asText();
		owner.request(
				"POST",
				"/api/v1/patents",
				recordBody("Preparation metric patent", "DZ-PREP", "In Preparation", Map.of()));
		owner.request(
				"POST",
				"/api/v1/patents",
				recordBody("Evaluating metric patent", "DZ-EVALUATING", "Under Evaluation", Map.of()));
		assertEquals(200, owner.request(
				"POST", "/api/v1/patents/" + pendingPatentId + "/submit", Map.of()).statusCode());
		assertEquals(200, owner.request(
				"POST", "/api/v1/patents/" + grantedPatentId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/patents/" + grantedPatentId + "/reviews",
				Map.of("decision", "Approved")).statusCode());

		Map<String, Object> startup = new LinkedHashMap<>(
				recordBody("Pending metric startup", "AgriTech", "SARL", Map.of()));
		startup.put("label", "Water efficient");
		String startupId = json(owner.request("POST", "/api/v1/startups", startup)).get("id").asText();
		assertEquals(200, owner.request(
				"POST", "/api/v1/startups/" + startupId + "/submit", Map.of()).statusCode());

		JsonNode personal = json(owner.request("GET", "/api/v1/dashboard/me", null));
		JsonNode personalProjects = personal.get("projects");
		assertEquals(4, personalProjects.get("total").asLong());
		assertEquals(1, personalProjects.get("draft").asLong());
		assertEquals(1, personalProjects.get("approved").asLong());
		assertEquals(1, personalProjects.get("pending").asLong());
		assertEquals(1, personalProjects.get("rejected").asLong());
		assertEquals(4, personal.get("patents").get("total").asLong());
		assertEquals(2, personal.get("patents").get("draft").asLong());
		assertEquals(1, personal.get("patents").get("pending").asLong());
		assertEquals(1, personal.get("patents").get("approved").asLong());
		assertEquals(1, personal.get("startups").get("pending").asLong());

		JsonNode institution = json(admin.request("GET", "/api/v1/dashboard/admin", null));
		assertEquals(baseline.get("projects").get("total").asLong() + 4,
				institution.get("projects").get("total").asLong());
		assertEquals(baseline.get("projects").get("draft").asLong() + 1,
				institution.get("projects").get("draft").asLong());
		assertEquals(baseline.get("projects").get("approved").asLong() + 1,
				institution.get("projects").get("approved").asLong());
		assertEquals(baseline.get("projects").get("pending").asLong() + 1,
				institution.get("projects").get("pending").asLong());
		assertEquals(baseline.get("projects").get("rejected").asLong() + 1,
				institution.get("projects").get("rejected").asLong());
		assertEquals(activeUsersBefore, institution.get("activeUsers").asLong());
		assertEquals(baseline.get("pendingReviews").asLong() + 3,
				institution.get("pendingReviews").asLong());
		assertEquals(baseline.get("patentsWithFilingActivity").asLong() + 3,
				institution.get("patentsWithFilingActivity").asLong());
		assertEquals(baseline.get("patentsGranted").asLong() + 1,
				institution.get("patentsGranted").asLong());
		assertEquals(baseline.get("startups").asLong() + 1, institution.get("startups").asLong());
		assertEquals(baseline.get("startupsWithLabels").asLong() + 1,
				institution.get("startupsWithLabels").asLong());
		assertFalse(institution.has("inventors"));
	}

	@Test
	void publicDirectoryReturnsOnlyAllowlistedApprovedSummaries() throws Exception {
		Actor owner = actor(UserRole.USER);
		Actor admin = actor(UserRole.ADMIN);
		String marker = UUID.randomUUID().toString();

		Map<String, Object> missingProjectTitle = projectBody(
				"Private draft " + marker,
				"Private draft description is long enough for project validation.",
				null);
		missingProjectTitle.remove("publicTitle");
		String missingProjectId = json(owner.request("POST", "/api/v1/projects", missingProjectTitle))
				.get("id").asText();
		assertEquals(400, owner.request(
				"POST", "/api/v1/projects/" + missingProjectId + "/submit", Map.of()).statusCode());

		Map<String, Object> sameTitleProject = projectBody(
				"Same title " + marker,
				"Private description is long enough for validation.",
				null);
		sameTitleProject.put("publicTitle", sameTitleProject.get("title"));
		String sameTitleProjectId = json(owner.request("POST", "/api/v1/projects", sameTitleProject))
				.get("id").asText();
		assertEquals(400, owner.request(
				"POST", "/api/v1/projects/" + sameTitleProjectId + "/submit", Map.of()).statusCode());

		Map<String, Object> missingPatentTitle = new LinkedHashMap<>(recordBody(
				"Private patent draft " + marker, "PRIVATE-REF", "In Preparation", Map.of()));
		missingPatentTitle.remove("publicTitle");
		String missingPatentId = json(owner.request("POST", "/api/v1/patents", missingPatentTitle))
				.get("id").asText();
		assertEquals(400, owner.request(
				"POST", "/api/v1/patents/" + missingPatentId + "/submit", Map.of()).statusCode());

		Map<String, Object> projectBody = projectBody(
				"PRIVATE-" + marker + "-PROJECT",
				"Internal description " + marker + " includes confidential technical data.",
				null);
		projectBody.put("publicTitle", "Safe project " + marker);
		projectBody.put("publicAbstract", "A short public overview " + marker);
		String projectId = json(owner.request("POST", "/api/v1/projects", projectBody)).get("id").asText();
		assertEquals(200, owner.request("POST", "/api/v1/projects/" + projectId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/projects/" + projectId + "/reviews",
				Map.of("decision", "Approved")).statusCode());

		Map<String, Object> patentBody = new LinkedHashMap<>(recordBody(
				"PRIVATE-" + marker + "-PATENT",
				"CONFIDENTIAL-FILING-" + marker,
				"Filed",
				Map.of("filingNumber", "CONFIDENTIAL-FILING-" + marker)));
		patentBody.put("publicTitle", "Safe patent " + marker);
		patentBody.put("publicAbstract", "Public invention overview " + marker);
		String patentId = json(owner.request("POST", "/api/v1/patents", patentBody)).get("id").asText();
		assertEquals(200, owner.request("POST", "/api/v1/patents/" + patentId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/patents/" + patentId + "/reviews",
				Map.of("decision", "Approved")).statusCode());

		Map<String, Object> startupBody = new LinkedHashMap<>(recordBody(
				"PRIVATE-" + marker + "-STARTUP",
				"AgriTech",
				"SARL",
				Map.of("products", "Private product detail " + marker, "partners", "Private partner")));
		startupBody.put("publicTitle", "Safe startup " + marker);
		startupBody.put("publicAbstract", "Public startup overview " + marker);
		String startupId = json(owner.request("POST", "/api/v1/startups", startupBody)).get("id").asText();
		assertEquals(200, owner.request("POST", "/api/v1/startups/" + startupId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/startups/" + startupId + "/reviews",
				Map.of("decision", "Approved")).statusCode());

		Map<String, Object> rejectedBody = projectBody(
				"Rejected private title " + marker,
				"Private rejected project description with sufficient length.",
				null);
		rejectedBody.put("publicTitle", "Rejected public title " + marker);
		String rejectedId = json(owner.request("POST", "/api/v1/projects", rejectedBody)).get("id").asText();
		assertEquals(200, owner.request("POST", "/api/v1/projects/" + rejectedId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/projects/" + rejectedId + "/reviews",
				Map.of("decision", "Rejected", "reason", "Not suitable for publication.")).statusCode());

		HttpResponse<String> response = anonymousGet(
				"/api/v1/public/innovations?q=" + marker + "&page=0&size=1");
		assertEquals(200, response.statusCode());
		JsonNode page = json(response);
		assertEquals(3, page.get("totalElements").asLong());
		assertEquals(3, page.get("totalPages").asInt());
		assertEquals(1, page.get("content").size());
		Set<String> allowedFields = Set.of("id", "type", "publicTitle", "publicAbstract", "domain", "faculty", "category");
		JsonNode publicSummary = page.get("content").get(0);
		assertEquals(allowedFields.size(), publicSummary.size());
		assertTrue(allowedFields.stream().allMatch(publicSummary::has));
		assertFalse(response.body().contains("PRIVATE-" + marker));
		assertFalse(response.body().contains("CONFIDENTIAL-FILING-" + marker));
		assertFalse(response.body().contains("Private product detail " + marker));

		HttpResponse<String> allSummaries = anonymousGet(
				"/api/v1/public/innovations?q=" + marker + "&size=50");
		JsonNode summaries = json(allSummaries).get("content");
		assertEquals(3, summaries.size());
		Set<String> publishedTypes = new java.util.HashSet<>();
		for (JsonNode summary : summaries) {
			assertEquals(allowedFields.size(), summary.size());
			assertTrue(allowedFields.stream().allMatch(summary::has));
			assertFalse(summary.has("title"));
			assertFalse(summary.has("description"));
			assertFalse(summary.has("ownerId"));
			publishedTypes.add(summary.get("type").asText());
		}
		assertEquals(Set.of("projects", "patents", "startups"), publishedTypes);

		HttpResponse<String> patents = anonymousGet(
				"/api/v1/public/innovations?type=patents&q=" + marker);
		assertEquals(1, json(patents).get("totalElements").asInt());
		assertEquals("patents", json(patents).get("content").get(0).get("type").asText());
		HttpResponse<String> domainFilter = anonymousGet(
				"/api/v1/public/innovations?type=projects&domain=agritech&q=" + marker);
		assertEquals(1, json(domainFilter).get("totalElements").asInt());
		HttpResponse<String> details = anonymousGet("/api/v1/public/innovations/projects/" + projectId);
		assertEquals(200, details.statusCode());
		assertFalse(details.body().contains("PRIVATE-" + marker));
		assertEquals(404, anonymousGet("/api/v1/public/innovations/projects/" + rejectedId).statusCode());
	}

	@Test
	void attachmentsAreValidatedPrivateAndAuthorizedForDownloadAndDeletion() throws Exception {
		Actor owner = actor(UserRole.USER);
		Actor other = actor(UserRole.USER);
		Actor admin = actor(UserRole.ADMIN);
		String projectId = json(owner.request("POST", "/api/v1/projects", projectBody(
				"Attachment target",
				"Project description is long enough for validation.",
				null))).get("id").asText();
		byte[] pdf = "%PDF-1.7\nprivate attachment".getBytes(StandardCharsets.US_ASCII);

		HttpResponse<String> unsupported = owner.upload(
				"/api/v1/projects/" + projectId + "/attachments",
				"spoofed.pdf",
				"application/pdf",
				"not a pdf".getBytes(StandardCharsets.US_ASCII));
		assertEquals(415, unsupported.statusCode());
		assertEquals(400, owner.upload(
				"/api/v1/projects/" + projectId + "/attachments",
				"../unsafe.pdf",
				"application/pdf",
				pdf).statusCode());

		HttpResponse<String> uploaded = owner.upload(
				"/api/v1/projects/" + projectId + "/attachments",
				"report.pdf",
				"application/pdf",
				pdf);
		assertEquals(201, uploaded.statusCode());
		JsonNode attachment = json(uploaded);
		String attachmentId = attachment.get("id").asText();
		assertEquals("report.pdf", attachment.get("name").asText());
		assertEquals("application/pdf", attachment.get("contentType").asText());
		assertFalse(uploaded.body().contains("storageKey"));
		assertFalse(uploaded.body().contains("private-files"));

		HttpResponse<String> projectList = owner.request("GET", "/api/v1/projects", null);
		assertEquals(attachmentId, json(projectList).get(0).get("files").get(0).get("id").asText());
		assertEquals(404, other.download("/api/v1/files/" + attachmentId + "/download").statusCode());

		HttpResponse<byte[]> download = owner.download("/api/v1/files/" + attachmentId + "/download");
		assertEquals(200, download.statusCode(), new String(download.body(), StandardCharsets.UTF_8));
		assertEquals("application/pdf", download.headers().firstValue("Content-Type").orElseThrow());
		assertEquals("nosniff", download.headers().firstValue("X-Content-Type-Options").orElseThrow());
		assertTrue(download.headers().firstValue("Content-Disposition").orElseThrow().contains("attachment"));
		assertEquals(new String(pdf, StandardCharsets.US_ASCII),
				new String(download.body(), StandardCharsets.US_ASCII));
		assertEquals(200, admin.download("/api/v1/files/" + attachmentId + "/download").statusCode());

		for (String kind : List.of("patents", "startups")) {
			String recordId = json(owner.request(
					"POST",
					"/api/v1/" + kind,
					recordBody("Private " + kind, "Private reference", "Draft", Map.of())))
					.get("id").asText();
			HttpResponse<String> recordAttachment = owner.upload(
					"/api/v1/" + kind + "/" + recordId + "/attachments",
					"record-attachment.pdf",
					"application/pdf",
					pdf);
			assertEquals(201, recordAttachment.statusCode());
			JsonNode recordWithAttachment = json(owner.request(
					"GET", "/api/v1/" + kind + "/" + recordId, null));
			assertEquals(json(recordAttachment).get("id").asText(),
					recordWithAttachment.get("files").get(0).get("id").asText());
			assertEquals(200, owner.download(
					"/api/v1/files/" + json(recordAttachment).get("id").asText() + "/download").statusCode());
		}

		assertEquals(404, other.request("DELETE", "/api/v1/files/" + attachmentId, null).statusCode());
		assertEquals(204, owner.request("DELETE", "/api/v1/files/" + attachmentId, null).statusCode());
		assertEquals(404, owner.download("/api/v1/files/" + attachmentId + "/download").statusCode());

		String publicationMarker = UUID.randomUUID().toString();
		Map<String, Object> publishableBody = projectBody(
				"Confidential project " + publicationMarker,
				"Private technical description for the project.",
				null);
		publishableBody.put("publicTitle", "Public project " + publicationMarker);
		String publishableId = json(owner.request("POST", "/api/v1/projects", publishableBody))
				.get("id").asText();
		HttpResponse<String> publishedAttachment = owner.upload(
				"/api/v1/projects/" + publishableId + "/attachments",
				"private-file-marker.pdf",
				"application/pdf",
				pdf);
		String publishedAttachmentId = json(publishedAttachment).get("id").asText();
		assertEquals(200, owner.request(
				"POST", "/api/v1/projects/" + publishableId + "/submit", Map.of()).statusCode());
		assertEquals(200, admin.request(
				"POST",
				"/api/v1/projects/" + publishableId + "/reviews",
				Map.of("decision", "Approved")).statusCode());
		assertEquals(200, owner.download(
				"/api/v1/files/" + publishedAttachmentId + "/download").statusCode());
		HttpResponse<String> publicSummary = anonymousGet(
				"/api/v1/public/innovations/projects/" + publishableId);
		assertEquals(200, publicSummary.statusCode());
		assertFalse(publicSummary.body().contains(publishedAttachmentId));
		assertFalse(publicSummary.body().contains("private-file-marker.pdf"));

		String submittedProjectId = json(owner.request(
				"POST",
				"/api/v1/projects",
				projectBody("Submitted project", "A second description that is long enough.", null)))
				.get("id").asText();
		assertEquals(200, owner.request(
				"POST", "/api/v1/projects/" + submittedProjectId + "/submit", Map.of()).statusCode());
		assertEquals(409, owner.upload(
				"/api/v1/projects/" + submittedProjectId + "/attachments",
				"report.pdf",
				"application/pdf",
				pdf).statusCode());

		assertEquals(401, anonymousGet("/api/v1/files/" + attachmentId + "/download").statusCode());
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
		body.put("publicTitle", "Publicly shared project");
		body.put("publicAbstract", "A brief overview for the public directory.");
		body.put("description", description);
		body.put("objectives", "Provide an efficient solution.");
		body.put("domain", "AgriTech");
		body.put("faculty", "Science and Technology");
		body.put("progress", "Idea");
		body.put("type", "Prototype");
		body.put("date", "2026-12-31");
		body.put("team", new Object[] { Map.of("name", "External collaborator", "role", "Engineer") });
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
				"publicTitle", "Publicly shared innovation",
				"publicAbstract", "A brief public overview.",
				"ref", ref,
				"status", status,
				"details", details);
	}

	private JsonNode json(HttpResponse<String> response) throws Exception {
		return objectMapper.readTree(response.body());
	}

	private HttpResponse<String> anonymousGet(String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:" + port + path))
				.header("Accept", "application/json")
				.GET()
				.build();
		return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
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

		private HttpResponse<String> upload(
				String path,
				String filename,
				String contentType,
				byte[] content) throws Exception {
			String boundary = "InnovationBoundary" + UUID.randomUUID();
			ByteArrayOutputStream body = new ByteArrayOutputStream();
			body.write(("--" + boundary + "\r\n"
					+ "Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n"
					+ "Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
			body.write(content);
			body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
			String csrfToken = json(request("GET", "/api/v1/auth/csrf", null)).get("token").asText();
			HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create("http://127.0.0.1:" + port + path))
					.header("Accept", "application/json")
					.header("Content-Type", "multipart/form-data; boundary=" + boundary)
					.header("X-CSRF-TOKEN", csrfToken)
					.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
					.build();
			return client.send(request, HttpResponse.BodyHandlers.ofString());
		}

		private HttpResponse<byte[]> download(String path) throws Exception {
			HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create("http://127.0.0.1:" + port + path))
					.header("Accept", "application/octet-stream")
					.GET()
					.build();
			return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
		}
	}
}
