package dz.univbiskra.innovation.record.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.record.RecordKind;
import dz.univbiskra.innovation.record.RecordService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class RecordController {

	private final RecordService records;

	public RecordController(RecordService records) {
		this.records = records;
	}

	@GetMapping("/{kind:patents|startups}")
	public List<RecordResponse> list(
			@PathVariable String kind,
			@AuthenticationPrincipal UserPrincipal actor) {
		return records.list(RecordKind.fromPath(kind), actor);
	}

	@PostMapping("/{kind:patents|startups}")
	@ResponseStatus(HttpStatus.CREATED)
	public RecordResponse create(
			@PathVariable String kind,
			@Valid @RequestBody RecordWriteRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return records.create(RecordKind.fromPath(kind), request, actor);
	}

	@GetMapping("/{kind:patents|startups}/{id}")
	public RecordResponse get(
			@PathVariable String kind,
			@PathVariable UUID id,
			@AuthenticationPrincipal UserPrincipal actor) {
		return records.get(RecordKind.fromPath(kind), id, actor);
	}

	@PutMapping("/{kind:patents|startups}/{id}")
	public RecordResponse update(
			@PathVariable String kind,
			@PathVariable UUID id,
			@Valid @RequestBody RecordWriteRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return records.update(RecordKind.fromPath(kind), id, request, actor);
	}

	@PostMapping("/{kind:patents|startups}/{id}/submit")
	public RecordResponse submit(
			@PathVariable String kind,
			@PathVariable UUID id,
			@AuthenticationPrincipal UserPrincipal actor) {
		return records.submit(RecordKind.fromPath(kind), id, actor);
	}

	@PostMapping("/{kind:patents|startups}/{id}/reviews")
	@PreAuthorize("hasRole('ADMIN')")
	public RecordResponse review(
			@PathVariable String kind,
			@PathVariable UUID id,
			@Valid @RequestBody RecordReviewRequest request,
			@AuthenticationPrincipal UserPrincipal actor) {
		return records.review(RecordKind.fromPath(kind), id, request, actor);
	}
}
