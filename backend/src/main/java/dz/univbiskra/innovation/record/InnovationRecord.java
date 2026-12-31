package dz.univbiskra.innovation.record;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dz.univbiskra.innovation.project.ProjectValidation;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

@Entity
@Table(name = "innovation_records")
public class InnovationRecord {

	@Id
	private UUID id;

	@Column(name = "owner_id", nullable = false)
	private UUID ownerId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private RecordKind kind;

	@Column(nullable = false, length = 250)
	private String title;

	@Column(name = "public_title", length = 250)
	private String publicTitle;

	@Column(name = "public_abstract", columnDefinition = "text")
	private String publicAbstract;

	@Column(name = "reference_code", nullable = false, length = 120)
	private String reference;

	@Column(name = "business_status", nullable = false, length = 80)
	private String status;

	@Column(length = 120)
	private String label;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private ProjectValidation validation;

	@ElementCollection
	@CollectionTable(name = "innovation_record_details", joinColumns = @JoinColumn(name = "record_id"))
	@MapKeyColumn(name = "detail_key", length = 80)
	@Column(name = "detail_value", nullable = false, columnDefinition = "text")
	private Map<String, String> details = new LinkedHashMap<>();

	@ElementCollection
	@CollectionTable(name = "innovation_record_files", joinColumns = @JoinColumn(name = "record_id"))
	@OrderColumn(name = "position")
	private List<RecordFileMetadata> files = new ArrayList<>();

	@OneToMany(mappedBy = "record", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("createdAt ASC")
	private List<InnovationReview> history = new ArrayList<>();

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected InnovationRecord() {
	}

	public InnovationRecord(
			UUID id,
			UUID ownerId,
			RecordKind kind,
			String title,
			String publicTitle,
			String publicAbstract,
			String reference,
			String status,
			String label,
			Map<String, String> details,
			List<RecordFileMetadata> files) {
		this.id = id;
		this.ownerId = ownerId;
		this.kind = kind;
		this.title = title;
		this.publicTitle = publicTitle;
		this.publicAbstract = publicAbstract;
		this.reference = reference;
		this.status = status;
		this.label = label;
		this.validation = ProjectValidation.DRAFT;
		this.details = new LinkedHashMap<>(details);
		this.files = new ArrayList<>(files);
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public void update(
			String title,
			String publicTitle,
			String publicAbstract,
			String reference,
			String status,
			String label,
			Map<String, String> details,
			List<RecordFileMetadata> files) {
		this.title = title;
		this.publicTitle = publicTitle;
		this.publicAbstract = publicAbstract;
		this.reference = reference;
		this.status = status;
		this.label = label;
		this.details.clear();
		this.details.putAll(details);
		this.files.clear();
		this.files.addAll(files);
	}

	public void submit() {
		this.validation = ProjectValidation.PENDING;
	}

	public void review(UUID adminId, String decision, String reason) {
		this.validation = "Approved".equals(decision) ? ProjectValidation.APPROVED : ProjectValidation.REJECTED;
		this.history.add(new InnovationReview(this, adminId, decision, reason));
	}

	public UUID getId() {
		return id;
	}

	public UUID getOwnerId() {
		return ownerId;
	}

	public RecordKind getKind() {
		return kind;
	}

	public String getTitle() {
		return title;
	}

	public String getPublicTitle() {
		return publicTitle;
	}

	public String getPublicAbstract() {
		return publicAbstract;
	}

	public String getReference() {
		return reference;
	}

	public String getStatus() {
		return status;
	}

	public String getLabel() {
		return label;
	}

	public ProjectValidation getValidation() {
		return validation;
	}

	public Map<String, String> getDetails() {
		return details;
	}

	public List<RecordFileMetadata> getFiles() {
		return files;
	}

	public List<InnovationReview> getHistory() {
		return history;
	}
}
