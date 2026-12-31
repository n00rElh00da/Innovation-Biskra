package dz.univbiskra.innovation.export;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.project.ProjectService;
import dz.univbiskra.innovation.project.api.ProjectResponse;
import dz.univbiskra.innovation.record.RecordKind;
import dz.univbiskra.innovation.record.RecordService;
import dz.univbiskra.innovation.record.api.RecordResponse;

@RestController
@RequestMapping("/api/v1/exports")
public class ExportController {

	private final ProjectService projects;
	private final RecordService records;

	public ExportController(ProjectService projects, RecordService records) {
		this.projects = projects;
		this.records = records;
	}

	@GetMapping(value = "/projects.csv", produces = "text/csv")
	public org.springframework.http.ResponseEntity<byte[]> projects(
			@AuthenticationPrincipal UserPrincipal actor,
			@RequestParam(required = false) String faculty,
			@RequestParam(required = false) String domain,
			@RequestParam(required = false) String type,
			@RequestParam(required = false) String validation,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		List<ProjectResponse> result = projects.list(actor).stream()
				.filter(project -> matches(faculty, project.faculty()))
				.filter(project -> matches(domain, project.domain()))
				.filter(project -> matches(type, project.type()))
				.filter(project -> matches(validation, project.validation()))
				.filter(project -> from == null || !project.date().isBefore(from))
				.filter(project -> to == null || !project.date().isAfter(to))
				.toList();
		String csv = rows(
				List.of("id", "title", "domain", "faculty", "progress", "validation"),
				result.stream().map(project -> List.of(
						project.id().toString(),
						project.title(),
						project.domain(),
						project.faculty(),
						project.progress(),
						project.validation())).toList());
		return CsvResponse.attachment("projects.csv", csv);
	}

	@GetMapping(value = "/patents.csv", produces = "text/csv")
	public org.springframework.http.ResponseEntity<byte[]> patents(@AuthenticationPrincipal UserPrincipal actor) {
		return records(RecordKind.PATENT, actor);
	}

	@GetMapping(value = "/startups.csv", produces = "text/csv")
	public org.springframework.http.ResponseEntity<byte[]> startups(@AuthenticationPrincipal UserPrincipal actor) {
		return records(RecordKind.STARTUP, actor);
	}

	private org.springframework.http.ResponseEntity<byte[]> records(RecordKind kind, UserPrincipal actor) {
		List<RecordResponse> results = records.list(kind, actor);
		String csv = rows(
				List.of("id", "title", "reference", "status", "validation"),
				results.stream().map(record -> List.of(
						record.id().toString(),
						record.title(),
						record.ref(),
						record.status(),
						record.validation())).toList());
		return CsvResponse.attachment(kind.toPath() + ".csv", csv);
	}

	private boolean matches(String filter, String value) {
		return filter == null || filter.isBlank() || filter.equals(value);
	}

	private String rows(List<String> header, List<List<String>> data) {
		return java.util.stream.Stream.concat(java.util.stream.Stream.of(header), data.stream())
				.map(row -> row.stream().map(CsvResponse::cell).collect(java.util.stream.Collectors.joining(",")))
				.collect(java.util.stream.Collectors.joining("\r\n"));
	}
}
