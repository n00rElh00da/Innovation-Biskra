package dz.univbiskra.innovation.record;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.AccountAuthorization;
import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.auth.UserRole;
import dz.univbiskra.innovation.project.ProjectValidation;
import dz.univbiskra.innovation.record.api.RecordFileRequest;
import dz.univbiskra.innovation.record.api.RecordResponse;
import dz.univbiskra.innovation.record.api.RecordReviewRequest;
import dz.univbiskra.innovation.record.api.RecordWriteRequest;

@Service
public class RecordService {

	private final InnovationRecordRepository records;
	private final AccountAuthorization authorization;

	public RecordService(InnovationRecordRepository records, AccountAuthorization authorization) {
		this.records = records;
		this.authorization = authorization;
	}

	@Transactional(readOnly = true)
	public List<RecordResponse> list(RecordKind kind, UserPrincipal actor) {
		List<InnovationRecord> results = actor.role() == UserRole.ADMIN
				? records.findAllByKindOrderByCreatedAtDesc(kind)
				: records.findAllByOwnerIdAndKindOrderByCreatedAtDesc(actor.id(), kind);
		return results.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public RecordResponse get(RecordKind kind, UUID id, UserPrincipal actor) {
		return toResponse(accessibleRecord(kind, id, actor));
	}

	@Transactional
	public RecordResponse create(RecordKind kind, RecordWriteRequest request, UserPrincipal actor) {
		InnovationRecord record = new InnovationRecord(
				UUID.randomUUID(),
				actor.id(),
				kind,
				request.title().trim(),
				trimToNull(request.publicTitle()),
				trimToNull(request.publicAbstract()),
				request.ref().trim(),
				request.status().trim(),
				trimToNull(request.label()),
				normalizeDetails(request.details()),
				toFiles(request.files()));
		return toResponse(records.save(record));
	}

	@Transactional
	public RecordResponse update(
			RecordKind kind,
			UUID id,
			RecordWriteRequest request,
			UserPrincipal actor) {
		InnovationRecord record = accessibleRecord(kind, id, actor);
		requireOwner(record, actor);
		if (record.getValidation() != ProjectValidation.DRAFT
				&& record.getValidation() != ProjectValidation.REJECTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft or rejected records can be edited.");
		}
		record.update(
				request.title().trim(),
		trimToNull(request.publicTitle()),
		trimToNull(request.publicAbstract()),
				request.ref().trim(),
				request.status().trim(),
				trimToNull(request.label()),
				normalizeDetails(request.details()),
				toFiles(request.files()));
		return toResponse(record);
	}

	@Transactional
	public RecordResponse submit(RecordKind kind, UUID id, UserPrincipal actor) {
		InnovationRecord record = accessibleRecord(kind, id, actor);
		requireOwner(record, actor);
		if (record.getValidation() != ProjectValidation.DRAFT
				&& record.getValidation() != ProjectValidation.REJECTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft or rejected records can be submitted.");
		}
		requirePublicTitle(record.getTitle(), record.getPublicTitle());
		record.submit();
		return toResponse(record);
	}

	@Transactional
	public RecordResponse review(
			RecordKind kind,
			UUID id,
			RecordReviewRequest request,
			UserPrincipal actor) {
		if (actor.role() != UserRole.ADMIN) {
			throw new AccessDeniedException("Only administrators can review records.");
		}
		InnovationRecord record = accessibleRecord(kind, id, actor);
		if (record.getValidation() != ProjectValidation.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending records can be reviewed.");
		}
		String reason = trimToNull(request.reason());
		if ("Rejected".equals(request.decision()) && reason == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required.");
		}
		record.review(actor.id(), request.decision(), reason);
		return toResponse(record);
	}

	private InnovationRecord accessibleRecord(RecordKind kind, UUID id, UserPrincipal actor) {
		InnovationRecord record = records.findByIdAndKind(id, kind)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found."));
		if (!authorization.canAccessOwnedResource(record.getOwnerId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found.");
		}
		return record;
	}

	private void requireOwner(InnovationRecord record, UserPrincipal actor) {
		if (!record.getOwnerId().equals(actor.id())) {
			throw new AccessDeniedException("Only the record owner can make this change.");
		}
	}

	private RecordResponse toResponse(InnovationRecord record) {
		return new RecordResponse(
				record.getId(),
				record.getOwnerId(),
				record.getTitle(),
				record.getPublicTitle(),
				record.getPublicAbstract(),
				record.getReference(),
				record.getStatus(),
				record.getLabel(),
				record.getValidation().toApiValue(),
				Map.copyOf(record.getDetails()),
				record.getFiles().stream()
						.map(file -> new RecordResponse.RecordFileResponse(file.getName(), file.getSize()))
						.toList(),
				record.getHistory().stream()
						.map(review -> new RecordResponse.RecordReviewResponse(
								review.getDecision(),
								review.getAdminId(),
								review.getCreatedAt().toString(),
								review.getReason()))
						.toList());
	}

	private Map<String, String> normalizeDetails(Map<String, String> details) {
		if (details == null) {
			return Map.of();
		}
		Map<String, String> normalized = new LinkedHashMap<>();
		details.forEach((key, value) -> normalized.put(key.trim(), value.trim()));
		return normalized;
	}

	private List<RecordFileMetadata> toFiles(List<RecordFileRequest> files) {
		return files == null ? List.of() : files.stream()
				.map(file -> new RecordFileMetadata(file.name().trim(), file.size()))
				.toList();
	}

	private String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private void requirePublicTitle(String privateTitle, String publicTitle) {
		if (publicTitle == null || publicTitle.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A distinct public-safe title is required before submission.");
		}
		if (publicTitle.equalsIgnoreCase(privateTitle)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The public-safe title must differ from the private title.");
		}
	}
}
