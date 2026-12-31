package dz.univbiskra.innovation.project.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectTeamMemberRequest(
		@NotBlank @Size(max = 120) String name,
		@NotBlank @Size(max = 120) String role) {
}
