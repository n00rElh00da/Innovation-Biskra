package dz.univbiskra.innovation.attachment;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
public class FileSystemPrivateFileStorage implements PrivateFileStorage {

	private static final Logger LOGGER = LoggerFactory.getLogger(FileSystemPrivateFileStorage.class);
	public static final long MAX_FILE_SIZE = 25L * 1024 * 1024;
	private static final int BUFFER_SIZE = 8192;
	private static final Set<PosixFilePermission> PRIVATE_DIRECTORY_PERMISSIONS = Set.of(
			PosixFilePermission.OWNER_READ,
			PosixFilePermission.OWNER_WRITE,
			PosixFilePermission.OWNER_EXECUTE);
	private static final Set<PosixFilePermission> PRIVATE_FILE_PERMISSIONS = Set.of(
			PosixFilePermission.OWNER_READ,
			PosixFilePermission.OWNER_WRITE);
	private final Path root;

	public FileSystemPrivateFileStorage(@Value("${app.storage.root}") Path root) {
		this.root = root.toAbsolutePath().normalize();
	}

	@Override
	public StoredFile store(MultipartFile file, String storageKey, String displayName) {
		if (file.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file is empty.");
		}
		if (file.getSize() > MAX_FILE_SIZE) {
			throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "Files must not exceed 25 MiB.");
		}

		String contentType = detectContentType(file, displayName);
		Path temporary = null;
		Path destination = storagePath(storageKey);
		try {
			Files.createDirectories(root);
			restrictPermissions(root, PRIVATE_DIRECTORY_PERMISSIONS);
			temporary = Files.createTempFile(root, ".upload-", ".tmp");
			restrictPermissions(temporary, PRIVATE_FILE_PERMISSIONS);
			MessageDigest digest = sha256();
			long size = copyBounded(file, temporary, digest);
			try {
				Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
			}
			catch (AtomicMoveNotSupportedException exception) {
				Files.move(temporary, destination);
			}
			return new StoredFile(size, contentType, HexFormat.of().formatHex(digest.digest()));
		}
		catch (IOException exception) {
			deleteQuietly(temporary);
			deleteQuietly(destination);
			throw new IllegalStateException("Could not store the uploaded file.", exception);
		}
		catch (RuntimeException exception) {
			deleteQuietly(temporary);
			deleteQuietly(destination);
			throw exception;
		}
	}

	@Override
	public InputStream open(String storageKey) {
		try {
			return Files.newInputStream(storagePath(storageKey));
		}
		catch (IOException exception) {
			throw new IllegalStateException("Stored attachment data is unavailable.", exception);
		}
	}

	@Override
	public void delete(String storageKey) {
		try {
			Files.deleteIfExists(storagePath(storageKey));
		}
		catch (IOException exception) {
			throw new IllegalStateException("Could not delete the stored attachment.", exception);
		}
	}

	private String detectContentType(MultipartFile file, String displayName) {
		String extension = extension(displayName);
		String detected;
		try (InputStream input = file.getInputStream()) {
			byte[] signature = input.readNBytes(8);
			if (startsWith(signature, new byte[] { '%', 'P', 'D', 'F', '-' })) {
				detected = "application/pdf";
				if (!extension.equals("pdf")) {
					throw unsupportedFile();
				}
			}
			else if (startsWith(signature, new byte[] {
					(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10 })) {
				detected = "image/png";
				if (!extension.equals("png")) {
					throw unsupportedFile();
				}
			}
			else if (startsWith(signature, new byte[] { (byte) 0xff, (byte) 0xd8, (byte) 0xff })) {
				detected = "image/jpeg";
				if (!extension.equals("jpg") && !extension.equals("jpeg")) {
					throw unsupportedFile();
				}
			}
			else {
				throw unsupportedFile();
			}
		}
		catch (IOException exception) {
			throw new IllegalStateException("Could not read the uploaded file.", exception);
		}

		String declared = file.getContentType();
		if (declared != null && !declared.isBlank()
				&& !declared.equalsIgnoreCase("application/octet-stream")
				&& !declared.equalsIgnoreCase(detected)) {
			throw unsupportedFile();
		}
		return detected;
	}

	private String extension(String displayName) {
		int dot = displayName.lastIndexOf('.');
		if (dot < 0 || dot == displayName.length() - 1) {
			throw unsupportedFile();
		}
		return displayName.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	private long copyBounded(MultipartFile file, Path destination, MessageDigest digest) throws IOException {
		long size = 0;
		try (InputStream input = new DigestInputStream(file.getInputStream(), digest);
				OutputStream output = Files.newOutputStream(destination)) {
			byte[] buffer = new byte[BUFFER_SIZE];
			int read;
			while ((read = input.read(buffer)) != -1) {
				size += read;
				if (size > MAX_FILE_SIZE) {
					throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "Files must not exceed 25 MiB.");
				}
				output.write(buffer, 0, read);
			}
		}
		return size;
	}

	private Path storagePath(String storageKey) {
		UUID.fromString(storageKey);
		Path path = root.resolve(storageKey).normalize();
		if (!path.getParent().equals(root)) {
			throw new IllegalArgumentException("Invalid storage key.");
		}
		return path;
	}

	private static boolean startsWith(byte[] value, byte[] prefix) {
		if (value.length < prefix.length) {
			return false;
		}
		for (int index = 0; index < prefix.length; index++) {
			if (value[index] != prefix[index]) {
				return false;
			}
		}
		return true;
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is not available.", exception);
		}
	}

	private static ResponseStatusException unsupportedFile() {
		return new ResponseStatusException(
				HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				"Only valid PDF, PNG, and JPEG files are accepted.");
	}

	private void deleteQuietly(Path path) {
		if (path == null) {
			return;
		}
		try {
			Files.deleteIfExists(path);
		} catch (IOException exception) {
			LOGGER.warn("Could not clean up private attachment storage file {}", path.getFileName(), exception);
		}
	}

	private void restrictPermissions(Path path, Set<PosixFilePermission> permissions) throws IOException {
		try {
			Files.setPosixFilePermissions(path, permissions);
		} catch (UnsupportedOperationException ignored) {
			// Windows uses inherited ACLs; POSIX hosts are restricted to the application account.
		}
	}
}
