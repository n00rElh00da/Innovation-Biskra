package dz.univbiskra.innovation.export;

import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class CsvResponse {

	private CsvResponse() {
	}

	public static ResponseEntity<byte[]> attachment(String filename, String csv) {
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString())
				.contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
				.body(("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8));
	}

	public static String cell(String value) {
		String safe = value == null ? "" : value;
		if (safe.matches("^[=+\\-@].*")) {
			safe = "'" + safe;
		}
		return "\"" + safe.replace("\"", "\"\"") + "\"";
	}
}
