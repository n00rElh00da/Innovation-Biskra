package dz.univbiskra.innovation.dashboard;

import java.util.UUID;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import dz.univbiskra.innovation.auth.UserAccountRepository;
import dz.univbiskra.innovation.auth.UserPrincipal;
import dz.univbiskra.innovation.auth.UserRole;
import dz.univbiskra.innovation.dashboard.DashboardResponse.Institution;
import dz.univbiskra.innovation.dashboard.DashboardResponse.Personal;
import dz.univbiskra.innovation.dashboard.DashboardResponse.StatusCounts;
import dz.univbiskra.innovation.project.ProjectRepository;
import dz.univbiskra.innovation.project.ProjectValidation;
import dz.univbiskra.innovation.record.InnovationRecordRepository;
import dz.univbiskra.innovation.record.RecordKind;

@Service
public class DashboardService {

	private final ProjectRepository projects;
	private final InnovationRecordRepository records;
	private final UserAccountRepository accounts;

	public DashboardService(
			ProjectRepository projects,
			InnovationRecordRepository records,
			UserAccountRepository accounts) {
		this.projects = projects;
		this.records = records;
		this.accounts = accounts;
	}

	@Transactional(readOnly = true)
	public Personal personal(UserPrincipal actor) {
		return new Personal(
				projectCounts(actor.id()),
				recordCounts(RecordKind.PATENT, actor.id()),
				recordCounts(RecordKind.STARTUP, actor.id()));
	}

	@Transactional(readOnly = true)
	public Institution institution(UserPrincipal actor) {
		if (actor.role() != UserRole.ADMIN) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access is required.");
		}
		long pendingReviews = projects.countByValidation(ProjectValidation.PENDING)
				+ records.countByKindAndValidation(RecordKind.PATENT, ProjectValidation.PENDING)
				+ records.countByKindAndValidation(RecordKind.STARTUP, ProjectValidation.PENDING);
		return new Institution(
				projectCounts(null),
				accounts.countByRoleAndActiveTrue(UserRole.USER),
				pendingReviews,
				records.countByKindAndStatusIn(
						RecordKind.PATENT,
						List.of("Filed", "Under Evaluation", "Granted")),
				records.countByKindAndStatus(RecordKind.PATENT, "Granted"),
				records.countByKind(RecordKind.STARTUP),
				records.countByKindAndLabelIsNotNull(RecordKind.STARTUP));
	}

	private StatusCounts projectCounts(UUID ownerId) {
		if (ownerId == null) {
			return new StatusCounts(
					projects.count(),
					projects.countByValidation(ProjectValidation.DRAFT),
					projects.countByValidation(ProjectValidation.APPROVED),
					projects.countByValidation(ProjectValidation.PENDING),
					projects.countByValidation(ProjectValidation.REJECTED));
		}
		return new StatusCounts(
				projects.countByOwnerId(ownerId),
				projects.countByOwnerIdAndValidation(ownerId, ProjectValidation.DRAFT),
				projects.countByOwnerIdAndValidation(ownerId, ProjectValidation.APPROVED),
				projects.countByOwnerIdAndValidation(ownerId, ProjectValidation.PENDING),
				projects.countByOwnerIdAndValidation(ownerId, ProjectValidation.REJECTED));
	}

	private StatusCounts recordCounts(RecordKind kind, UUID ownerId) {
		return new StatusCounts(
				records.countByOwnerIdAndKind(ownerId, kind),
				records.countByOwnerIdAndKindAndValidation(ownerId, kind, ProjectValidation.DRAFT),
				records.countByOwnerIdAndKindAndValidation(ownerId, kind, ProjectValidation.APPROVED),
				records.countByOwnerIdAndKindAndValidation(ownerId, kind, ProjectValidation.PENDING),
				records.countByOwnerIdAndKindAndValidation(ownerId, kind, ProjectValidation.REJECTED));
	}
}
