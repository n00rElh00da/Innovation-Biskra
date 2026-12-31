package dz.univbiskra.innovation.project.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectFileRequest(
		@NotBlank @Size(max = 255) String name,
		@Min(0) @jakarta.validation.constraints.Max(26214400) long size) {
}
