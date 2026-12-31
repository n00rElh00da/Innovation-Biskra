package dz.univbiskra.innovation.record;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public enum RecordKind {
	PATENT,
	STARTUP;

	public static RecordKind fromPath(String value) {
		return switch (value.toLowerCase()) {
			case "patents" -> PATENT;
			case "startups" -> STARTUP;
			default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record type not found.");
		};
	}

	public String toPath() {
		return name().toLowerCase() + "s";
	}
}
