package dz.univbiskra.innovation.project.api;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import dz.univbiskra.innovation.attachment.AttachmentResponse;

public record ProjectResponse(
		UUID id,
		UUID ownerId,
		String title,
		String publicTitle,
		String publicAbstract,
		String description,
		String objectives,
		String domain,
		String faculty,
		String progress,
		String validation,
		String type,
		LocalDate date,
		String keywords,
		String supervisor,
		List<ProjectTeamMemberResponse> team,
		List<AttachmentResponse> files,
		List<ProjectReviewResponse> history) {

	public record ProjectTeamMemberResponse(String name, String role) {
	}

	public record ProjectReviewResponse(String decision, UUID adminId, String at, String reason) {
	}
}
