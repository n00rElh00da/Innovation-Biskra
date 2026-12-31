package dz.univbiskra.innovation.profile.api;

import java.util.UUID;

public record ProfileResponse(
		UUID id,
		String email,
		String firstName,
		String lastName,
		String phone,
		String status,
		String level,
		String faculty,
		String department,
		String speciality,
		String laboratory) {
}
