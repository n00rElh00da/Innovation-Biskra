package dz.univbiskra.innovation.attachment;

import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.AccountAuthorization;
import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.project.Project;
import dz.univbiskra.innovation.project.ProjectRepository;
import dz.univbiskra.innovation.project.ProjectValidation;
import dz.univbiskra.innovation.record.InnovationRecord;
import dz.univbiskra.innovation.record.InnovationRecordRepository;
import dz.univbiskra.innovation.record.RecordKind;

@Service
public class AttachmentService {

	private static final Logger LOGGER = LoggerFactory.getLogger(AttachmentService.class);
	private static final String COLLECTION = "attachments";

	private final ProjectRepository projects;
	private final InnovationRecordRepository records;
	private final AccountAuthorization authorization;
	private final MongoTemplate mongoTemplate;
	private final PrivateFileStorage storage;

	public AttachmentService(
			ProjectRepository projects,
			InnovationRecordRepository records,
			AccountAuthorization authorization,
			MongoTemplate mongoTemplate,
			PrivateFileStorage storage) {
		this.projects = projects;
		this.records = records;
		this.authorization = authorization;
		this.mongoTemplate = mongoTemplate;
		this.storage = storage;
	}

	public AttachmentResponse upload(String resourceType, UUID resourceId, MultipartFile file, UserPrincipal actor) {
		Resource resource = accessibleResource(resourceType, resourceId);
		requireEditable(resource);
		String displayName = safeFilename(file.getOriginalFilename());
		String storageKey = UUID.randomUUID().toString();
		PrivateFileStorage.StoredFile stored = storage.store(file, storageKey, displayName);
		String attachmentId = UUID.randomUUID().toString();
		Instant createdAt = Instant.now();
		AttachmentDocument document = new AttachmentDocument(
				attachmentId,
				attachmentId,
				resource.type(),
				resource.id().toString(),
				"PROJECT".equals(resource.type()) ? resource.id().toString() : null,
				actor.id().toString(),
				storageKey,
				displayName,
				stored.contentType(),
				stored.size(),
				stored.checksum(),
				"PRIVATE",
				createdAt,
				null,
				null);
		try {
			mongoTemplate.insert(document, COLLECTION);
		}
		catch (RuntimeException exception) {
			try {
				storage.delete(storageKey);
			}
			catch (RuntimeException cleanupException) {
				exception.addSuppressed(cleanupException);
				LOGGER.error("Could not clean up file after attachment metadata insert failed attachmentId={}",
						attachmentId,
						cleanupException);
			}
			throw exception;
		}
		LOGGER.info("Attachment uploaded attachmentId={} resourceType={} resourceId={} actorId={}",
				attachmentId, resource.type(), resourceId, actor.id());
		return response(document);
	}

	public List<AttachmentResponse> list(String resourceType, UUID resourceId) {
		Query query = Query.query(Criteria.where("resourceType").is(resourceType)
				.and("resourceId").is(resourceId.toString())
				.and("deletedAt").exists(false))
				.with(Sort.by(Sort.Direction.ASC, "createdAt"));
		return mongoTemplate.find(query, AttachmentDocument.class, COLLECTION).stream()
				.map(this::response)
				.toList();
	}

	public DownloadableAttachment download(UUID attachmentId, UserPrincipal actor) {
		AttachmentDocument document = findActive(attachmentId);
		accessibleResource(resourcePath(document.resourceType()), UUID.fromString(document.resourceId()));
		LOGGER.info("Attachment downloaded attachmentId={} actorId={}", attachmentId, actor.id());
		return new DownloadableAttachment(document, storage.open(document.storageKey()));
	}

	public void delete(UUID attachmentId, UserPrincipal actor) {
		AttachmentDocument document = findIncludingDeleted(attachmentId);
		Resource resource = accessibleResource(resourcePath(document.resourceType()), UUID.fromString(document.resourceId()));
		requireEditable(resource);
		if (document.deletedAt() == null) {
			Query query = Query.query(Criteria.where("attachmentId").is(attachmentId.toString())
					.and("deletedAt").exists(false));
			Update update = new Update()
					.set("deletedAt", Instant.now())
					.set("deletedBy", actor.id().toString());
			mongoTemplate.updateFirst(query, update, AttachmentDocument.class, COLLECTION);
		}
		try {
			storage.delete(document.storageKey());
		}
		catch (RuntimeException exception) {
			LOGGER.error("Attachment tombstoned but stored bytes could not be removed attachmentId={}",
					attachmentId,
					exception);
			throw exception;
		}
		LOGGER.info("Attachment deleted attachmentId={} resourceType={} resourceId={} actorId={}",
				attachmentId, document.resourceType(), document.resourceId(), actor.id());
	}

	private AttachmentDocument findActive(UUID attachmentId) {
		Query query = Query.query(Criteria.where("attachmentId").is(attachmentId.toString())
				.and("deletedAt").exists(false));
		AttachmentDocument document = mongoTemplate.findOne(query, AttachmentDocument.class, COLLECTION);
		if (document == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found.");
		}
		return document;
	}

	private AttachmentDocument findIncludingDeleted(UUID attachmentId) {
		AttachmentDocument document = mongoTemplate.findOne(
				Query.query(Criteria.where("attachmentId").is(attachmentId.toString())),
				AttachmentDocument.class,
				COLLECTION);
		if (document == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found.");
		}
		return document;
	}

	private Resource accessibleResource(String resourceType, UUID resourceId) {
		Resource resource;
		switch (resourceType) {
			case "projects" -> {
				Project project = projects.findById(resourceId)
						.orElseThrow(() -> notFound("Project"));
				resource = new Resource("PROJECT", project.getId(), project.getOwnerId(), project.getValidation());
			}
			case "patents", "startups" -> {
				RecordKind kind = RecordKind.fromPath(resourceType);
				InnovationRecord record = records.findByIdAndKind(resourceId, kind)
						.orElseThrow(() -> notFound("Record"));
				resource = new Resource(kind.name(), record.getId(), record.getOwnerId(), record.getValidation());
			}
			default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource type not found.");
		}
		if (!authorization.canAccessOwnedResource(resource.ownerId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found.");
		}
		return resource;
	}

	private void requireEditable(Resource resource) {
		if (resource.validation() != ProjectValidation.DRAFT
				&& resource.validation() != ProjectValidation.REJECTED) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Attachments can only be changed while the resource is a draft or rejected.");
		}
	}

	private String safeFilename(String suppliedName) {
		if (suppliedName == null || suppliedName.isBlank() || suppliedName.length() > 255
				|| suppliedName.contains("/") || suppliedName.contains("\\")
				|| suppliedName.chars().anyMatch(Character::isISOControl)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The filename is not valid.");
		}
		String normalized = Normalizer.normalize(suppliedName.trim(), Normalizer.Form.NFC);
		if (normalized.isBlank() || normalized.equals(".") || normalized.equals("..")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The filename is not valid.");
		}
		return normalized;
	}

	private AttachmentResponse response(AttachmentDocument document) {
		return new AttachmentResponse(
				UUID.fromString(document.attachmentId()),
				document.originalFilename(),
				document.fileSize(),
				document.contentType(),
				document.createdAt());
	}

	private static ResponseStatusException notFound(String resource) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found.");
	}

	private static String resourcePath(String resourceType) {
		return switch (resourceType) {
			case "PROJECT" -> "projects";
			case "PATENT" -> "patents";
			case "STARTUP" -> "startups";
			default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource type not found.");
		};
	}

	private record Resource(String type, UUID id, UUID ownerId, ProjectValidation validation) {
	}

	public record DownloadableAttachment(AttachmentDocument metadata, java.io.InputStream content) {
	}
}
