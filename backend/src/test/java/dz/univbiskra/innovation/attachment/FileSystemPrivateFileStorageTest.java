package dz.univbiskra.innovation.attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class FileSystemPrivateFileStorageTest {

	@TempDir
	Path root;

	@Test
	void storesOnlySignatureVerifiedFilesUnderRandomKeys() throws Exception {
		FileSystemPrivateFileStorage storage = new FileSystemPrivateFileStorage(root);
		byte[] content = "%PDF-1.7\nprivate content".getBytes(StandardCharsets.US_ASCII);
		String key = UUID.randomUUID().toString();

		PrivateFileStorage.StoredFile stored = storage.store(
				new MockMultipartFile("file", "report.pdf", "application/pdf", content),
				key,
				"report.pdf");

		assertEquals(content.length, stored.size());
		assertEquals("application/pdf", stored.contentType());
		assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content)),
				stored.checksum());
		assertTrue(Files.exists(root.resolve(key)));
		assertThrows(ResponseStatusException.class, () -> storage.store(
				new MockMultipartFile("file", "spoofed.pdf", "application/pdf", "not a PDF".getBytes(StandardCharsets.US_ASCII)),
				UUID.randomUUID().toString(),
				"spoofed.pdf"));
		try (var files = Files.list(root)) {
			assertEquals(1, files.count());
		}

		storage.delete(key);
		assertFalse(Files.exists(root.resolve(key)));
	}

	@Test
	void acceptsPngAndJpegSignatures() {
		FileSystemPrivateFileStorage storage = new FileSystemPrivateFileStorage(root);
		byte[] png = new byte[] {
				(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 1 };
		byte[] jpeg = new byte[] {
				(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe0, 0, 1 };

		assertEquals("image/png", store(storage, "image.png", "image/png", png));
		assertEquals("image/jpeg", store(storage, "image.jpg", "image/jpeg", jpeg));
	}

	@Test
	void acceptsExactlyTwentyFiveMebibytes() {
		FileSystemPrivateFileStorage storage = new FileSystemPrivateFileStorage(root);
		byte[] content = new byte[(int) FileSystemPrivateFileStorage.MAX_FILE_SIZE];
		System.arraycopy("%PDF-1.7".getBytes(StandardCharsets.US_ASCII), 0, content, 0, 8);
		String key = UUID.randomUUID().toString();

		PrivateFileStorage.StoredFile stored = storage.store(
				new MockMultipartFile("file", "maximum.pdf", "application/pdf", content),
				key,
				"maximum.pdf");

		assertEquals(FileSystemPrivateFileStorage.MAX_FILE_SIZE, stored.size());
		storage.delete(key);
	}

	@Test
	void rejectsFilesLargerThanTwentyFiveMebibytes() throws Exception {
		FileSystemPrivateFileStorage storage = new FileSystemPrivateFileStorage(root);
		byte[] tooLarge = new byte[(int) FileSystemPrivateFileStorage.MAX_FILE_SIZE + 1];
		MockMultipartFile upload = new MockMultipartFile("file", "large.pdf", "application/pdf", tooLarge);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> storage.store(upload, UUID.randomUUID().toString(), "large.pdf"));

		assertEquals(413, exception.getStatusCode().value());
		try (var files = Files.list(root)) {
			assertEquals(0, files.count());
		}
	}

	private String store(
			FileSystemPrivateFileStorage storage,
			String filename,
			String contentType,
			byte[] content) {
		String key = UUID.randomUUID().toString();
		PrivateFileStorage.StoredFile stored = storage.store(
				new MockMultipartFile("file", filename, contentType, content),
				key,
				filename);
		storage.delete(key);
		return stored.contentType();
	}
}
