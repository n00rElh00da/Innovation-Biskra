package dz.univbiskra.innovation.profile.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
		@NotBlank @Size(max = 60) String firstName,
		@NotBlank @Size(max = 60) String lastName,
		@Size(max = 40) String phone,
		@Size(max = 80) String status,
		@Size(max = 120) String level,
		@Size(max = 150) String faculty,
		@Size(max = 150) String department,
		@Size(max = 150) String speciality,
		@Size(max = 150) String laboratory) {
}
