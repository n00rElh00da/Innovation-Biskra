package dz.univbiskra.innovation.project.api;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProjectWriteRequest(
		@NotBlank @Size(max = 250) String title,
		@Size(max = 250) String publicTitle,
		@Size(max = 2000) String publicAbstract,
		@NotBlank @Size(min = 20, max = 10000) String description,
		@Size(max = 10000) String objectives,
		@NotBlank @Size(max = 120) String domain,
		@NotBlank @Size(max = 150) String faculty,
		@NotBlank @Pattern(regexp = "Idea|Prototype|Pilot|Commercialisation") String progress,
		@NotBlank @Size(max = 60) String type,
		@NotNull LocalDate date,
		@Size(max = 500) String keywords,
		@Size(max = 150) String supervisor,
		@Size(max = 50) List<@NotNull @Valid ProjectTeamMemberRequest> team,
		@Size(max = 20) List<@NotNull @Valid ProjectFileRequest> files) {
}
