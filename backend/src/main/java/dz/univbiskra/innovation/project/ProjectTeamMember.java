package dz.univbiskra.innovation.project;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ProjectTeamMember {

	@Column(name = "member_name", nullable = false, length = 120)
	private String name;

	@Column(name = "member_role", nullable = false, length = 120)
	private String role;

	protected ProjectTeamMember() {
	}

	public ProjectTeamMember(String name, String role) {
		this.name = name;
		this.role = role;
	}

	public String getName() {
		return name;
	}

	public String getRole() {
		return role;
	}
}
