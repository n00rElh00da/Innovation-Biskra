package dz.univbiskra.innovation.attachment;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document("attachments")
public record AttachmentDocument(
		@Id String mongoId,
		String attachmentId,
		String resourceType,
		String resourceId,
		@Field(value = "projectId", write = Field.Write.NON_NULL)
		String projectId,
		String uploaderId,
		String storageKey,
		String originalFilename,
		String contentType,
		long fileSize,
		String checksum,
		String confidentiality,
		Instant createdAt,
		@Field(value = "deletedAt", write = Field.Write.NON_NULL)
		Instant deletedAt,
		@Field(value = "deletedBy", write = Field.Write.NON_NULL)
		String deletedBy) {
}
