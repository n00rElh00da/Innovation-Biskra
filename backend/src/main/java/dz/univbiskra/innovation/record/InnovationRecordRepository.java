package dz.univbiskra.innovation.record;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import dz.univbiskra.innovation.project.ProjectValidation;

public interface InnovationRecordRepository extends JpaRepository<InnovationRecord, UUID> {

	List<InnovationRecord> findAllByKindOrderByCreatedAtDesc(RecordKind kind);

	List<InnovationRecord> findAllByOwnerIdAndKindOrderByCreatedAtDesc(UUID ownerId, RecordKind kind);

	Optional<InnovationRecord> findByIdAndKind(UUID id, RecordKind kind);

	long countByKind(RecordKind kind);

	long countByKindAndValidation(RecordKind kind, ProjectValidation validation);

	long countByOwnerIdAndKind(UUID ownerId, RecordKind kind);

	long countByOwnerIdAndKindAndValidation(UUID ownerId, RecordKind kind, ProjectValidation validation);

	long countByKindAndStatusNot(RecordKind kind, String status);

	long countByKindAndStatus(RecordKind kind, String status);

	long countByKindAndLabelIsNotNull(RecordKind kind);
}
