package dz.univbiskra.innovation.publication.api;

import java.util.List;

public record PublicInnovationPage(
		List<PublicInnovationSummary> content,
		int page,
		int size,
		long totalElements,
		int totalPages) {
}
