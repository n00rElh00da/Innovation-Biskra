package dz.univbiskra.innovation.common.config;

import java.util.List;

import org.bson.Document;

final class MongoDocumentSchemas {

	private static final String UUID_PATTERN =
			"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";

	private MongoDocumentSchemas() {
	}

	static Document projectSpecs() {
		return schema(
				List.of("projectId", "schemaVersion"),
				new Document("projectId", uuidString())
						.append("schemaVersion", new Document("bsonType", "int").append("minimum", 1))
						.append("technicalDomain", boundedString(120))
						.append("methodology", boundedString(10000))
						.append("technologies", boundedStringArray(100, 120))
						.append("expectedResults", boundedString(10000))
						.append("technicalRequirements", boundedString(10000))
						.append("customAttributes", new Document("bsonType", "object").append("maxProperties", 100))
						.append("createdAt", new Document("bsonType", "date"))
						.append("updatedAt", new Document("bsonType", "date")));
	}

	static Document progressReports() {
		return schema(
				List.of("reportId", "projectId", "authorId", "title", "progressPercentage", "createdAt"),
				new Document("reportId", uuidString())
						.append("projectId", uuidString())
						.append("authorId", uuidString())
						.append("title", boundedString(250))
						.append("description", boundedString(10000))
						.append("progressPercentage",
								new Document("bsonType", "int").append("minimum", 0).append("maximum", 100))
						.append("achievements", boundedStringArray(50, 1000))
						.append("challenges", boundedStringArray(50, 1000))
						.append("nextSteps", boundedStringArray(50, 1000))
						.append("attachmentIds", uuidStringArray(50))
						.append("createdAt", new Document("bsonType", "date")));
	}

	static Document attachments() {
		return schema(
				List.of("attachmentId", "resourceType", "resourceId", "uploaderId", "storageKey",
						"originalFilename", "contentType", "fileSize", "checksum", "confidentiality", "createdAt"),
				new Document("attachmentId", uuidString())
						.append("resourceType", new Document("bsonType", "string")
								.append("enum", List.of("PROJECT", "PATENT", "STARTUP")))
						.append("resourceId", uuidString())
						.append("projectId", uuidString())
						.append("uploaderId", uuidString())
						.append("storageKey", boundedString(128))
						.append("originalFilename", boundedString(255))
						.append("contentType", boundedString(120))
						.append("fileSize", new Document("bsonType", "long").append("minimum", 1L).append("maximum", 26214400L))
						.append("checksum", new Document("bsonType", "string").append("pattern", "^[0-9a-fA-F]{64}$"))
						.append("confidentiality", new Document("bsonType", "string")
								.append("enum", List.of("PRIVATE", "RESTRICTED")))
						.append("deletedAt", new Document("bsonType", "date"))
						.append("deletedBy", uuidString())
						.append("createdAt", new Document("bsonType", "date")));
	}

	private static Document schema(List<String> required, Document properties) {
		return new Document("$jsonSchema",
				new Document("bsonType", "object")
						.append("required", required)
						.append("properties", properties));
	}

	private static Document uuidString() {
		return new Document("bsonType", "string").append("pattern", UUID_PATTERN);
	}

	private static Document boundedString(int maximumLength) {
		return new Document("bsonType", "string").append("maxLength", maximumLength);
	}

	private static Document boundedStringArray(int maximumItems, int maximumLength) {
		return new Document("bsonType", "array")
				.append("maxItems", maximumItems)
				.append("items", boundedString(maximumLength));
	}

	private static Document uuidStringArray(int maximumItems) {
		return new Document("bsonType", "array")
				.append("maxItems", maximumItems)
				.append("items", uuidString());
	}
}
