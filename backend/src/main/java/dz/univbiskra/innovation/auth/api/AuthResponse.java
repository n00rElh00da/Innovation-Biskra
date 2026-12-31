package dz.univbiskra.innovation.auth.api;

import java.util.UUID;

import dz.univbiskra.innovation.auth.UserRole;

public record AuthResponse(UUID id, String name, String email, UserRole role) {
}
