package dz.univbiskra.innovation.attachment;

import java.io.InputStream;

import org.springframework.web.multipart.MultipartFile;

public interface PrivateFileStorage {

	StoredFile store(MultipartFile file, String storageKey, String displayName);

	InputStream open(String storageKey);

	void delete(String storageKey);

	record StoredFile(long size, String contentType, String checksum) {
	}
}
