package dz.univbiskra.innovation.attachment;

import java.time.Instant;
import java.util.UUID;

public record AttachmentResponse(
		UUID id,
		String name,
		long size,
		String contentType,
		Instant uploadedAt) {
}
