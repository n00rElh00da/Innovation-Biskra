package dz.univbiskra.innovation.record.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecordFileRequest(
		@NotBlank @Size(max = 255) String name,
		@Min(0) @Max(26214400) long size) {
}
