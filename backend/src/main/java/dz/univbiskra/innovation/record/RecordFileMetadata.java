package dz.univbiskra.innovation.record;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class RecordFileMetadata {

	@Column(name = "file_name", nullable = false, length = 255)
	private String name;

	@Column(name = "file_size", nullable = false)
	private long size;

	protected RecordFileMetadata() {
	}

	public RecordFileMetadata(String name, long size) {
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
