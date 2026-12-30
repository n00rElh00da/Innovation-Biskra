package dz.univbiskra.innovation.common.config;

import java.util.Date;

import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

import com.mongodb.MongoCommandException;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.ValidationLevel;
import com.mongodb.client.model.ValidationOptions;

@Component
public class MongoDocumentInitializer implements ApplicationRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(MongoDocumentInitializer.class);
	private static final int NAMESPACE_EXISTS = 48;
	private static final String INITIAL_SCHEMA_VERSION = "V1__document_collections";

	private final MongoTemplate mongoTemplate;

	public MongoDocumentInitializer(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	@Override
	public void run(ApplicationArguments args) {
		MongoDatabase database = mongoTemplate.getDb();
		ensureCollection(database, "project_specs", MongoDocumentSchemas.projectSpecs());
		ensureCollection(database, "progress_reports", MongoDocumentSchemas.progressReports());
		ensureCollection(database, "attachments", MongoDocumentSchemas.attachments());

		mongoTemplate.indexOps("project_specs")
				.createIndex(new Index().on("projectId", Sort.Direction.ASC).named("uq_project_specs_project_id").unique());
		mongoTemplate.indexOps("progress_reports")
				.createIndex(new Index().on("reportId", Sort.Direction.ASC).named("uq_progress_reports_report_id").unique());
		mongoTemplate.indexOps("progress_reports")
				.createIndex(new Index()
						.on("projectId", Sort.Direction.ASC)
						.on("createdAt", Sort.Direction.DESC)
						.named("ix_progress_reports_project_created"));
		mongoTemplate.indexOps("attachments")
				.createIndex(new Index().on("attachmentId", Sort.Direction.ASC).named("uq_attachments_id").unique());
		mongoTemplate.indexOps("attachments")
				.createIndex(new Index().on("storageKey", Sort.Direction.ASC).named("uq_attachments_storage_key").unique());
		mongoTemplate.indexOps("attachments")
				.createIndex(new Index()
						.on("resourceType", Sort.Direction.ASC)
						.on("resourceId", Sort.Direction.ASC)
						.on("createdAt", Sort.Direction.DESC)
						.named("ix_attachments_resource_created"));

		database.getCollection("schema_migrations").updateOne(
				new Document("_id", INITIAL_SCHEMA_VERSION),
				new Document("$setOnInsert", new Document(
						"description", "Create validated project document collections")
						.append("appliedAt", new Date())),
				new UpdateOptions().upsert(true));

		LOGGER.info("MongoDB document validators and indexes are ready at schema version {}.", INITIAL_SCHEMA_VERSION);
	}

	private void ensureCollection(MongoDatabase database, String name, Document validator) {
		CreateCollectionOptions options = new CreateCollectionOptions()
				.validationOptions(new ValidationOptions()
						.validator(validator)
						.validationLevel(ValidationLevel.STRICT));
		try {
			database.createCollection(name, options);
		}
		catch (MongoCommandException exception) {
			if (exception.getErrorCode() != NAMESPACE_EXISTS) {
				throw exception;
			}
			database.runCommand(new Document("collMod", name)
					.append("validator", validator)
					.append("validationLevel", "strict"));
		}
	}
}
