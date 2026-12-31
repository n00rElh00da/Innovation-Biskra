package dz.univbiskra.innovation.project.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.project.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

	private final ProjectService projects;

	public ProjectController(ProjectService projects) {
		this.projects = projects;
	}

	@GetMapping
	public List<ProjectResponse> list(@AuthenticationPrincipal UserPrincipal actor) {
		return projects.list(actor);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ProjectResponse create(
			@Valid @RequestBody ProjectWriteRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return projects.create(request, actor);
	}

	@GetMapping("/{id}")
	public ProjectResponse get(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal actor) {
		return projects.get(id, actor);
	}

	@PutMapping("/{id}")
	public ProjectResponse update(
			@PathVariable UUID id,
			@Valid @RequestBody ProjectWriteRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return projects.update(id, request, actor);
	}

	@PatchMapping("/{id}/progress")
	public ProjectResponse setProgress(
			@PathVariable UUID id,
			@Valid @RequestBody ProgressRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return projects.setProgress(id, request.progress(), actor);
	}

	@PostMapping("/{id}/submit")
	public ProjectResponse submit(@PathVariable UUID id, @AuthenticationPrincipal UserPrincipal actor) {
		return projects.submit(id, actor);
	}

	@PostMapping("/{id}/reviews")
	@PreAuthorize("hasRole('ADMIN')")
	public ProjectResponse review(
			@PathVariable UUID id,
			@Valid @RequestBody ProjectReviewRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return projects.review(id, request, actor);
	}

	public record ProgressRequest(
			@NotBlank @Pattern(regexp = "Idea|Prototype|Pilot|Commercialisation") String progress) {
	}
}
