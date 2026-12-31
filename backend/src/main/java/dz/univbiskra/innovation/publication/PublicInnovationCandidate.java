package dz.univbiskra.innovation.publication;

import java.time.Instant;
import java.util.UUID;

public record PublicInnovationCandidate(
		UUID id,
		String publicTitle,
		String publicAbstract,
		String domain,
		String faculty,
		String category,
		Instant sortAt) {

	public PublicInnovationCandidate(UUID id, String publicTitle, String publicAbstract, Instant sortAt) {
		this(id, publicTitle, publicAbstract, null, null, null, sortAt);
	}
}
