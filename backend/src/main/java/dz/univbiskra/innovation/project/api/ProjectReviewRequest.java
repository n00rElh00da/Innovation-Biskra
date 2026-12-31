package dz.univbiskra.innovation.project.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProjectReviewRequest(
		@NotBlank @Pattern(regexp = "Approved|Rejected") String decision,
		@Size(max = 1000) String reason) {
}
