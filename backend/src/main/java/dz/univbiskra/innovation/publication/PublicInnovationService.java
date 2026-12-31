package dz.univbiskra.innovation.publication;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.project.ProjectRepository;
import dz.univbiskra.innovation.project.ProjectValidation;
import dz.univbiskra.innovation.publication.api.PublicInnovationPage;
import dz.univbiskra.innovation.publication.api.PublicInnovationSummary;
import dz.univbiskra.innovation.record.InnovationRecordRepository;
import dz.univbiskra.innovation.record.RecordKind;

@Service
public class PublicInnovationService {

	private static final Set<String> TYPES = Set.of("projects", "patents", "startups");
	private static final int MAX_PAGE = 100;
	private static final int MAX_SIZE = 50;

	private final ProjectRepository projects;
	private final InnovationRecordRepository records;

	public PublicInnovationService(ProjectRepository projects, InnovationRecordRepository records) {
		this.projects = projects;
		this.records = records;
	}

	@Transactional(readOnly = true)
	public PublicInnovationPage list(
			String type,
			String domain,
			String faculty,
			String query,
			int page,
			int size) {
		validate(type, domain, faculty, query, page, size);
		String normalizedQuery = normalize(query);
		String normalizedDomain = normalize(domain);
		String normalizedFaculty = normalize(faculty);
		int fetchLimit = Math.multiplyExact(page + 1, size);
		PageRequest limit = PageRequest.of(0, fetchLimit);
		List<Candidate> matches = new ArrayList<>();
		long total = 0;

		if (type == null || type.equals("projects")) {
			matches.addAll(projects.findPublicCandidates(
							ProjectValidation.APPROVED,
							normalizedDomain,
							normalizedFaculty,
							normalizedQuery,
							limit).stream()
					.map(candidate -> new Candidate("projects", candidate))
					.toList());
			total += projects.countPublicCandidates(
					ProjectValidation.APPROVED, normalizedDomain, normalizedFaculty, normalizedQuery);
		}

		if (normalizedDomain.isEmpty() && normalizedFaculty.isEmpty()) {
			if (type == null || type.equals("patents")) {
				total += addRecords(matches, RecordKind.PATENT, normalizedQuery, limit);
			}
			if (type == null || type.equals("startups")) {
				total += addRecords(matches, RecordKind.STARTUP, normalizedQuery, limit);
			}
		}

		matches.sort(Comparator
				.comparing((Candidate candidate) -> candidate.value().sortAt()).reversed()
				.thenComparing(candidate -> candidate.type())
				.thenComparing(candidate -> candidate.value().id()));
		int start = page * size;
		List<PublicInnovationSummary> content = matches.stream()
				.skip(start)
				.limit(size)
				.map(candidate -> summary(candidate.type(), candidate.value()))
				.toList();
		int totalPages = (int) Math.min(Integer.MAX_VALUE, (total + size - 1) / size);
		return new PublicInnovationPage(content, page, size, total, totalPages);
	}

	@Transactional(readOnly = true)
	public PublicInnovationSummary get(String type, UUID id) {
		if (type == null || !TYPES.contains(type)) {
			throw notFound();
		}
		PublicInnovationCandidate candidate = switch (type) {
			case "projects" -> projects.findPublicCandidateById(id, ProjectValidation.APPROVED).orElseThrow(this::notFound);
			case "patents" -> records.findPublicCandidateByIdAndKind(id, RecordKind.PATENT, ProjectValidation.APPROVED).orElseThrow(this::notFound);
			case "startups" -> records.findPublicCandidateByIdAndKind(id, RecordKind.STARTUP, ProjectValidation.APPROVED).orElseThrow(this::notFound);
			default -> throw notFound();
		};
		return summary(type, candidate);
	}

	private long addRecords(
			List<Candidate> matches,
			RecordKind kind,
			String query,
			PageRequest limit) {
		String type = kind.toPath();
		matches.addAll(records.findPublicCandidates(kind, ProjectValidation.APPROVED, query, limit).stream()
				.map(candidate -> new Candidate(type, candidate))
				.toList());
		return records.countPublicCandidates(kind, ProjectValidation.APPROVED, query);
	}

	private PublicInnovationSummary summary(String type, PublicInnovationCandidate candidate) {
		return new PublicInnovationSummary(
				candidate.id(),
				type,
				candidate.publicTitle(),
				candidate.publicAbstract(),
				candidate.domain(),
				candidate.faculty(),
				candidate.category());
	}

	private void validate(String type, String domain, String faculty, String query, int page, int size) {
		if (type != null && !TYPES.contains(type)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported innovation type.");
		}
		if ((domain != null && domain.length() > 120)
				|| (faculty != null && faculty.length() > 150)
				|| (query != null && query.length() > 120)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A public directory filter is too long.");
		}
		if (page < 0 || page > MAX_PAGE || size < 1 || size > MAX_SIZE) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid public directory page or size.");
		}
	}

	private String normalize(String value) {
		return value == null || value.isBlank() ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
	}

	private ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Approved public summary not found.");
	}

	private record Candidate(String type, PublicInnovationCandidate value) {
	}
}
