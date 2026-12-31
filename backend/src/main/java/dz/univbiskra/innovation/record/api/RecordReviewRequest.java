package dz.univbiskra.innovation.record.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RecordReviewRequest(
		@NotBlank @Pattern(regexp = "Approved|Rejected") String decision,
		@Size(max = 1000) String reason) {
}
