package dz.univbiskra.innovation.record;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Collection;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import dz.univbiskra.innovation.publication.PublicInnovationCandidate;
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

	long countByKindAndStatusIn(RecordKind kind, Collection<String> statuses);

	long countByKindAndStatus(RecordKind kind, String status);

	long countByKindAndLabelIsNotNull(RecordKind kind);

	@Query("""
			SELECT new dz.univbiskra.innovation.publication.PublicInnovationCandidate(
				r.id, r.publicTitle, r.publicAbstract, r.updatedAt)
			FROM InnovationRecord r
			WHERE r.kind = :kind AND r.validation = :approved
				AND r.publicTitle IS NOT NULL AND trim(r.publicTitle) <> ''
				AND (:query = ''
					OR lower(r.publicTitle) LIKE concat('%', :query, '%')
					OR lower(coalesce(r.publicAbstract, '')) LIKE concat('%', :query, '%'))
			ORDER BY r.updatedAt DESC, r.id
			""")
	List<PublicInnovationCandidate> findPublicCandidates(
			@Param("kind") RecordKind kind,
			@Param("approved") ProjectValidation approved,
			@Param("query") String query,
			Pageable pageable);

	@Query("""
			SELECT count(r)
			FROM InnovationRecord r
			WHERE r.kind = :kind AND r.validation = :approved
				AND r.publicTitle IS NOT NULL AND trim(r.publicTitle) <> ''
				AND (:query = ''
					OR lower(r.publicTitle) LIKE concat('%', :query, '%')
					OR lower(coalesce(r.publicAbstract, '')) LIKE concat('%', :query, '%'))
			""")
	long countPublicCandidates(
			@Param("kind") RecordKind kind,
			@Param("approved") ProjectValidation approved,
			@Param("query") String query);

	@Query("""
			SELECT new dz.univbiskra.innovation.publication.PublicInnovationCandidate(
				r.id, r.publicTitle, r.publicAbstract, r.updatedAt)
			FROM InnovationRecord r
			WHERE r.id = :id AND r.kind = :kind AND r.validation = :approved
				AND r.publicTitle IS NOT NULL AND trim(r.publicTitle) <> ''
			""")
	Optional<PublicInnovationCandidate> findPublicCandidateByIdAndKind(
			@Param("id") UUID id,
			@Param("kind") RecordKind kind,
			@Param("approved") ProjectValidation approved);
}
