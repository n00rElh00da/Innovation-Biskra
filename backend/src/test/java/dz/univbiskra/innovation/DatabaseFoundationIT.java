package dz.univbiskra.innovation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.sql.Timestamp;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.mongodb.client.MongoCollection;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class DatabaseFoundationIT {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private MongoTemplate mongoTemplate;

	@Test
	void flywayCreatesInstitutionCatalogWithArchiveAwareUniqueness() {
		assertNotNull(jdbcTemplate.queryForObject(
				"SELECT to_regclass('public.faculties')::text",
				String.class));
		assertNotNull(jdbcTemplate.queryForObject(
				"SELECT to_regclass('public.departments')::text",
				String.class));
		assertNotNull(jdbcTemplate.queryForObject(
				"SELECT to_regclass('public.laboratories')::text",
				String.class));
		assertTrue(jdbcTemplate.queryForObject(
				"SELECT EXISTS (SELECT 1 FROM flyway_schema_history WHERE version = '1' AND success)",
				Boolean.class));
		assertTrue(jdbcTemplate.queryForObject(
				"SELECT EXISTS (SELECT 1 FROM pg_indexes WHERE indexname = 'uq_faculties_active_code')",
				Boolean.class));
	}

	@Test
	void catalogAllowsArchivedCodeReuseAndMaintainsUpdateTimestamps() {
		UUID originalId = UUID.randomUUID();
		jdbcTemplate.update(
				"INSERT INTO faculties (id, code, name) VALUES (?, 'FAC', 'Original faculty')",
				originalId);
		assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
				"INSERT INTO faculties (id, code, name) VALUES (?, 'fac', 'Duplicate faculty')",
				UUID.randomUUID()));

		jdbcTemplate.update(
				"UPDATE faculties SET updated_at = TIMESTAMPTZ '2000-01-01 00:00:00+00', name = 'Renamed faculty' WHERE id = ?",
				originalId);
		Timestamp updatedAt = jdbcTemplate.queryForObject(
				"SELECT updated_at FROM faculties WHERE id = ?",
				Timestamp.class,
				originalId);
		assertTrue(updatedAt.toInstant().isAfter(java.time.Instant.parse("2020-01-01T00:00:00Z")));

		jdbcTemplate.update(
				"UPDATE faculties SET is_active = FALSE, archived_at = CURRENT_TIMESTAMP WHERE id = ?",
				originalId);
		jdbcTemplate.update(
				"INSERT INTO faculties (id, code, name) VALUES (?, 'fac', 'Replacement faculty')",
				UUID.randomUUID());
	}

	@Test
	void mongoCollectionsEnforceRequiredFieldsAndCreateIndexes() {
		MongoCollection<Document> projectSpecs = mongoTemplate.getCollection("project_specs");
		assertThrows(DataAccessException.class, () -> mongoTemplate.insert(
				new Document("schemaVersion", 1),
				"project_specs"));
		assertFalse(mongoTemplate.indexOps("project_specs").getIndexInfo().isEmpty());
		assertNotNull(mongoTemplate.getCollection("schema_migrations")
				.find(new Document("_id", "V1__document_collections"))
				.first());

		String projectId = UUID.randomUUID().toString();
		Document validSpec = new Document("projectId", projectId)
				.append("schemaVersion", 1)
				.append("technicalDomain", "Renewable energy");
		projectSpecs.insertOne(validSpec);
		assertTrue(mongoTemplate.exists(
				org.springframework.data.mongodb.core.query.Query.query(
						org.springframework.data.mongodb.core.query.Criteria.where("projectId").is(projectId)),
				"project_specs"));
	}
}
