package dz.univbiskra.innovation.record.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RecordResponse(
		UUID id,
		UUID ownerId,
		String title,
		String publicTitle,
		String publicAbstract,
		String ref,
		String status,
		String label,
		String validation,
		Map<String, String> details,
		List<RecordFileResponse> files,
		List<RecordReviewResponse> history) {

	public record RecordFileResponse(String name, long size) {
	}

	public record RecordReviewResponse(String decision, UUID adminId, String at, String reason) {
	}
}
