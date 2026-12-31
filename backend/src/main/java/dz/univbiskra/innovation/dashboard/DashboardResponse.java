package dz.univbiskra.innovation.dashboard;

public final class DashboardResponse {

	private DashboardResponse() {
	}

	public record StatusCounts(long total, long approved, long pending, long rejected) {
	}

	public record Personal(
			StatusCounts projects,
			StatusCounts patents,
			StatusCounts startups) {
	}

	public record Institution(
			StatusCounts projects,
			long inventors,
			long patentsFiled,
			long patentsGranted,
			long startups,
			long labels) {
	}
}
