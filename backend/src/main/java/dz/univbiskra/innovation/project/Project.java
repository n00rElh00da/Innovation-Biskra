package dz.univbiskra.innovation.project;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

@Entity
@Table(name = "projects")
public class Project {

	@Id
	private UUID id;

	@Column(name = "owner_id", nullable = false)
	private UUID ownerId;

	@Column(nullable = false, length = 250)
	private String title;

	@Column(name = "public_title", length = 250)
	private String publicTitle;

	@Column(name = "public_abstract", columnDefinition = "text")
	private String publicAbstract;

	@Column(nullable = false, columnDefinition = "text")
	private String description;

	@Column(columnDefinition = "text")
	private String objectives;

	@Column(nullable = false, length = 120)
	private String domain;

	@Column(nullable = false, length = 150)
	private String faculty;

	@Column(nullable = false, length = 32)
	private String progress;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private ProjectValidation validation;

	@Column(name = "project_type", nullable = false, length = 60)
	private String type;

	@Column(name = "start_date", nullable = false)
	private LocalDate date;

	@Column(length = 500)
	private String keywords;

	@Column(length = 150)
	private String supervisor;

	@ElementCollection
	@CollectionTable(name = "project_team_members", joinColumns = @JoinColumn(name = "project_id"))
	@OrderColumn(name = "position")
	private List<ProjectTeamMember> team = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "project_files", joinColumns = @JoinColumn(name = "project_id"))
	@OrderColumn(name = "position")
	private List<ProjectFileMetadata> files = new ArrayList<>();

	@OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("createdAt ASC")
	private List<ProjectReview> history = new ArrayList<>();

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Project() {
	}

	public Project(
			UUID id,
			UUID ownerId,
			String title,
			String publicTitle,
			String publicAbstract,
			String description,
			String objectives,
			String domain,
			String faculty,
			String progress,
			ProjectValidation validation,
			String type,
			LocalDate date,
			String keywords,
			String supervisor,
			List<ProjectTeamMember> team,
			List<ProjectFileMetadata> files) {
		this.id = id;
		this.ownerId = ownerId;
		this.title = title;
		this.publicTitle = publicTitle;
		this.publicAbstract = publicAbstract;
		this.description = description;
		this.objectives = objectives;
		this.domain = domain;
		this.faculty = faculty;
		this.progress = progress;
		this.validation = validation;
		this.type = type;
		this.date = date;
		this.keywords = keywords;
		this.supervisor = supervisor;
		this.team = new ArrayList<>(team);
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
			String description,
			String objectives,
			String domain,
			String faculty,
			String progress,
			String type,
			LocalDate date,
			String keywords,
			String supervisor,
			List<ProjectTeamMember> team,
			List<ProjectFileMetadata> files) {
		this.title = title;
		this.publicTitle = publicTitle;
		this.publicAbstract = publicAbstract;
		this.description = description;
		this.objectives = objectives;
		this.domain = domain;
		this.faculty = faculty;
		this.progress = progress;
		this.type = type;
		this.date = date;
		this.keywords = keywords;
		this.supervisor = supervisor;
		this.team.clear();
		this.team.addAll(team);
		this.files.clear();
		this.files.addAll(files);
		this.validation = ProjectValidation.DRAFT;
	}

	public void setProgress(String progress) {
		this.progress = progress;
	}

	public void submit() {
		this.validation = ProjectValidation.PENDING;
	}

	public void review(UUID adminId, String decision, String reason) {
		this.validation = "Approved".equals(decision) ? ProjectValidation.APPROVED : ProjectValidation.REJECTED;
		this.history.add(new ProjectReview(this, adminId, decision, reason));
	}

	public UUID getId() {
		return id;
	}

	public UUID getOwnerId() {
		return ownerId;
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

	public String getDescription() {
		return description;
	}

	public String getObjectives() {
		return objectives;
	}

	public String getDomain() {
		return domain;
	}

	public String getFaculty() {
		return faculty;
	}

	public String getProgress() {
		return progress;
	}

	public ProjectValidation getValidation() {
		return validation;
	}

	public String getType() {
		return type;
	}

	public LocalDate getDate() {
		return date;
	}

	public String getKeywords() {
		return keywords;
	}

	public String getSupervisor() {
		return supervisor;
	}

	public List<ProjectTeamMember> getTeam() {
		return team;
	}

	public List<ProjectFileMetadata> getFiles() {
		return files;
	}

	public List<ProjectReview> getHistory() {
		return history;
	}
}
