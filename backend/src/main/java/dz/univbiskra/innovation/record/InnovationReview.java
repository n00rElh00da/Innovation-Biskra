package dz.univbiskra.innovation.record;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "innovation_reviews")
public class InnovationReview {

	@Id
	private UUID id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "record_id", nullable = false)
	private InnovationRecord record;

	@Column(name = "admin_id", nullable = false)
	private UUID adminId;

	@Column(nullable = false, length = 16)
	private String decision;

	@Column(length = 1000)
	private String reason;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected InnovationReview() {
	}

	public InnovationReview(InnovationRecord record, UUID adminId, String decision, String reason) {
		this.id = UUID.randomUUID();
		this.record = record;
		this.adminId = adminId;
		this.decision = decision;
		this.reason = reason;
		this.createdAt = Instant.now();
	}

	public UUID getAdminId() {
		return adminId;
	}

	public String getDecision() {
		return decision;
	}

	public String getReason() {
		return reason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
