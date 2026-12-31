package dz.univbiskra.innovation.project;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ProjectFileMetadata {

	@Column(name = "file_name", nullable = false, length = 255)
	private String name;

	@Column(name = "file_size", nullable = false)
	private long size;

	protected ProjectFileMetadata() {
	}

	public ProjectFileMetadata(String name, long size) {
		this.name = name;
		this.size = size;
	}

	public String getName() {
		return name;
	}

	public long getSize() {
		return size;
	}
}
