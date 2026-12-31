package dz.univbiskra.innovation.publication.api;

import java.util.UUID;

public record PublicInnovationSummary(
		UUID id,
		String type,
		String publicTitle,
		String publicAbstract,
		String domain,
		String faculty,
		String category) {
}
