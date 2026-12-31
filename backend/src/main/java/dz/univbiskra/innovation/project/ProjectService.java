package dz.univbiskra.innovation.project;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.AccountAuthorization;
import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.auth.UserRole;
import dz.univbiskra.innovation.project.api.ProjectFileRequest;
import dz.univbiskra.innovation.project.api.ProjectResponse;
import dz.univbiskra.innovation.project.api.ProjectReviewRequest;
import dz.univbiskra.innovation.project.api.ProjectTeamMemberRequest;
import dz.univbiskra.innovation.project.api.ProjectWriteRequest;

@Service
public class ProjectService {

	private final ProjectRepository projects;
	private final AccountAuthorization authorization;

	public ProjectService(ProjectRepository projects, AccountAuthorization authorization) {
		this.projects = projects;
		this.authorization = authorization;
	}

	@Transactional(readOnly = true)
	public List<ProjectResponse> list(UserPrincipal actor) {
		List<Project> results = actor.role() == UserRole.ADMIN
				? projects.findAllByOrderByCreatedAtDesc()
				: projects.findAllByOwnerIdOrderByCreatedAtDesc(actor.id());
		return results.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ProjectResponse get(UUID id, UserPrincipal actor) {
		return toResponse(accessibleProject(id, actor));
	}

	@Transactional
	public ProjectResponse create(ProjectWriteRequest request, UserPrincipal actor) {
		Project project = new Project(
				UUID.randomUUID(),
				actor.id(),
				request.title().trim(),
				trimToNull(request.publicTitle()),
				trimToNull(request.publicAbstract()),
				request.description().trim(),
				trimToNull(request.objectives()),
				request.domain().trim(),
				request.faculty().trim(),
				request.progress(),
				ProjectValidation.DRAFT,
				request.type().trim(),
				request.date(),
				trimToNull(request.keywords()),
				trimToNull(request.supervisor()),
				toTeam(request.team()),
				toFiles(request.files()));
		return toResponse(projects.save(project));
	}

	@Transactional
	public ProjectResponse update(UUID id, ProjectWriteRequest request, UserPrincipal actor) {
		Project project = accessibleProject(id, actor);
		requireOwner(project, actor);
		project.update(
				request.title().trim(),
				trimToNull(request.publicTitle()),
				trimToNull(request.publicAbstract()),
				request.description().trim(),
				trimToNull(request.objectives()),
				request.domain().trim(),
				request.faculty().trim(),
				request.progress(),
				request.type().trim(),
				request.date(),
				trimToNull(request.keywords()),
				trimToNull(request.supervisor()),
				toTeam(request.team()),
				toFiles(request.files()));
		return toResponse(project);
	}

	@Transactional
	public ProjectResponse setProgress(UUID id, String progress, UserPrincipal actor) {
		Project project = accessibleProject(id, actor);
		requireOwner(project, actor);
		project.setProgress(progress);
		return toResponse(project);
	}

	@Transactional
	public ProjectResponse submit(UUID id, UserPrincipal actor) {
		Project project = accessibleProject(id, actor);
		requireOwner(project, actor);
		if (project.getValidation() != ProjectValidation.DRAFT
				&& project.getValidation() != ProjectValidation.REJECTED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft or rejected projects can be submitted.");
		}
		requirePublicTitle(project.getTitle(), project.getPublicTitle());
		project.submit();
		return toResponse(project);
	}

	@Transactional
	public ProjectResponse review(UUID id, ProjectReviewRequest request, UserPrincipal actor) {
		if (actor.role() != UserRole.ADMIN) {
			throw new AccessDeniedException("Only administrators can review projects.");
		}
		Project project = accessibleProject(id, actor);
		if (project.getValidation() != ProjectValidation.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending projects can be reviewed.");
		}
		String reason = trimToNull(request.reason());
		if ("Rejected".equals(request.decision()) && reason == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required.");
		}
		project.review(actor.id(), request.decision(), reason);
		return toResponse(project);
	}

	@Transactional(readOnly = true)
	public List<Project> entitiesFor(UserPrincipal actor) {
		return actor.role() == UserRole.ADMIN
				? projects.findAllByOrderByCreatedAtDesc()
				: projects.findAllByOwnerIdOrderByCreatedAtDesc(actor.id());
	}

	private Project accessibleProject(UUID id, UserPrincipal actor) {
		Project project = projects.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found."));
		if (!authorization.canAccessOwnedResource(project.getOwnerId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found.");
		}
		return project;
	}

	private void requireOwner(Project project, UserPrincipal actor) {
		if (!project.getOwnerId().equals(actor.id())) {
			throw new AccessDeniedException("Only the project owner can make this change.");
		}
	}

	private ProjectResponse toResponse(Project project) {
		return new ProjectResponse(
				project.getId(),
				project.getOwnerId(),
				project.getTitle(),
				project.getPublicTitle(),
				project.getPublicAbstract(),
				project.getDescription(),
				project.getObjectives(),
				project.getDomain(),
				project.getFaculty(),
				project.getProgress(),
				project.getValidation().toApiValue(),
				project.getType(),
				project.getDate(),
				project.getKeywords(),
				project.getSupervisor(),
				project.getTeam().stream()
						.map(member -> new ProjectResponse.ProjectTeamMemberResponse(member.getName(), member.getRole()))
						.toList(),
				project.getFiles().stream()
						.map(file -> new ProjectResponse.ProjectFileResponse(file.getName(), file.getSize()))
						.toList(),
				project.getHistory().stream()
						.map(review -> new ProjectResponse.ProjectReviewResponse(
								review.getDecision(),
								review.getAdminId(),
								review.getCreatedAt().toString(),
								review.getReason()))
						.toList());
	}

	private List<ProjectTeamMember> toTeam(List<ProjectTeamMemberRequest> team) {
		return team == null ? List.of() : team.stream()
				.map(member -> new ProjectTeamMember(member.name().trim(), member.role().trim()))
				.toList();
	}

	private List<ProjectFileMetadata> toFiles(List<ProjectFileRequest> files) {
		return files == null ? List.of() : files.stream()
				.map(file -> new ProjectFileMetadata(file.name().trim(), file.size()))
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
