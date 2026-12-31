package dz.univbiskra.innovation.project;

public enum ProjectValidation {
	DRAFT,
	PENDING,
	APPROVED,
	REJECTED;

	public String toApiValue() {
		return switch (this) {
			case DRAFT -> "Draft";
			case PENDING -> "Pending";
			case APPROVED -> "Approved";
			case REJECTED -> "Rejected";
		};
	}
}
