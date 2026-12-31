package dz.univbiskra.innovation.auth.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
		@NotBlank @Size(max = 60) String firstName,
		@NotBlank @Size(max = 60) String lastName,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 8, max = 128) String password,
		@Size(max = 40) String phone,
		@Size(max = 80) String status,
		@Size(max = 120) String level,
		@Size(max = 150) String faculty,
		@Size(max = 150) String department,
		@Size(max = 150) String speciality,
		@Size(max = 150) String laboratory) {
}
