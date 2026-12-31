package dz.univbiskra.innovation.record.api;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecordWriteRequest(
		@NotBlank @Size(max = 250) String title,
		@Size(max = 250) String publicTitle,
		@Size(max = 2000) String publicAbstract,
		@NotBlank @Size(max = 120) String ref,
		@NotBlank @Size(max = 80) String status,
		@Size(max = 120) String label,
		@Size(max = 100) Map<@NotBlank @Size(max = 80) String, @NotNull @Size(max = 10000) String> details,
		@Size(max = 20) List<@NotNull @Valid RecordFileRequest> files) {
}
