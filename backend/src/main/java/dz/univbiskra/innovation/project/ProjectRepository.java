package dz.univbiskra.innovation.project;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import dz.univbiskra.innovation.publication.PublicInnovationCandidate;
public interface ProjectRepository extends JpaRepository<Project, UUID> {

	List<Project> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

	List<Project> findAllByOrderByCreatedAtDesc();

	long countByOwnerId(UUID ownerId);

	long countByOwnerIdAndValidation(UUID ownerId, ProjectValidation validation);

	long countByValidation(ProjectValidation validation);

	@Query("""
			SELECT new dz.univbiskra.innovation.publication.PublicInnovationCandidate(
				p.id, p.publicTitle, p.publicAbstract, p.domain, p.faculty, p.type, p.updatedAt)
			FROM Project p
			WHERE p.validation = :approved
				AND p.publicTitle IS NOT NULL
				AND trim(p.publicTitle) <> ''
				AND (:domain = '' OR lower(p.domain) = :domain)
				AND (:faculty = '' OR lower(p.faculty) = :faculty)
				AND (:query = ''
					OR lower(p.publicTitle) LIKE concat('%', :query, '%')
					OR lower(coalesce(p.publicAbstract, '')) LIKE concat('%', :query, '%'))
			ORDER BY p.updatedAt DESC, p.id
			""")
	List<PublicInnovationCandidate> findPublicCandidates(
			@Param("approved") ProjectValidation approved,
			@Param("domain") String domain,
			@Param("faculty") String faculty,
			@Param("query") String query,
			Pageable pageable);

	@Query("""
			SELECT count(p)
			FROM Project p
			WHERE p.validation = :approved
				AND p.publicTitle IS NOT NULL
				AND trim(p.publicTitle) <> ''
				AND (:domain = '' OR lower(p.domain) = :domain)
				AND (:faculty = '' OR lower(p.faculty) = :faculty)
				AND (:query = ''
					OR lower(p.publicTitle) LIKE concat('%', :query, '%')
					OR lower(coalesce(p.publicAbstract, '')) LIKE concat('%', :query, '%'))
			""")
	long countPublicCandidates(
			@Param("approved") ProjectValidation approved,
			@Param("domain") String domain,
			@Param("faculty") String faculty,
			@Param("query") String query);

	@Query("""
			SELECT new dz.univbiskra.innovation.publication.PublicInnovationCandidate(
				p.id, p.publicTitle, p.publicAbstract, p.domain, p.faculty, p.type, p.updatedAt)
			FROM Project p
			WHERE p.id = :id AND p.validation = :approved
				AND p.publicTitle IS NOT NULL AND trim(p.publicTitle) <> ''
			""")
	Optional<PublicInnovationCandidate> findPublicCandidateById(
			@Param("id") UUID id,
			@Param("approved") ProjectValidation approved);
}
