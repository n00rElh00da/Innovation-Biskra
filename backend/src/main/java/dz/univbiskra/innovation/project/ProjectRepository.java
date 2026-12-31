package dz.univbiskra.innovation.project;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

	List<Project> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

	List<Project> findAllByOrderByCreatedAtDesc();

	long countByOwnerId(UUID ownerId);

	long countByOwnerIdAndValidation(UUID ownerId, ProjectValidation validation);

	long countByValidation(ProjectValidation validation);
}
