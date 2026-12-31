package dz.univbiskra.innovation.dashboard;

public final class DashboardResponse {

	private DashboardResponse() {
	}

	public record StatusCounts(long total, long draft, long approved, long pending, long rejected) {
	}

	public record Personal(
			StatusCounts projects,
			StatusCounts patents,
			StatusCounts startups) {
	}

	public record Institution(
			StatusCounts projects,
			long activeUsers,
			long pendingReviews,
			long patentsWithFilingActivity,
			long patentsGranted,
			long startups,
			long startupsWithLabels) {
	}
}
