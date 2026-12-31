package dz.univbiskra.innovation.auth;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_accounts")
public class UserAccount {

	@Id
	private UUID id;

	@Column(nullable = false, length = 254)
	private String email;

	@Column(name = "display_name", nullable = false, length = 120)
	private String displayName;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private UserRole role;

	@Column(name = "is_active", nullable = false)
	private boolean active;

	@Column(name = "first_name", length = 60)
	private String firstName;

	@Column(name = "last_name", length = 60)
	private String lastName;

	@Column(length = 40)
	private String phone;

	@Column(length = 80)
	private String status;

	@Column(length = 120)
	private String level;

	@Column(length = 150)
	private String faculty;

	@Column(length = 150)
	private String department;

	@Column(length = 150)
	private String speciality;

	@Column(length = 150)
	private String laboratory;

	protected UserAccount() {
	}

	public UserAccount(
			UUID id,
			String email,
			String displayName,
			String passwordHash,
			UserRole role,
			boolean active) {
		this.id = id;
		this.email = email;
		this.displayName = displayName;
		this.passwordHash = passwordHash;
		this.role = role;
		this.active = active;
	}

	public UUID getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public UserRole getRole() {
		return role;
	}

	public boolean isActive() {
		return active;
	}

	public void updateProfile(
			String firstName,
			String lastName,
			String phone,
			String status,
			String level,
			String faculty,
			String department,
			String speciality,
			String laboratory) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.phone = phone;
		this.status = status;
		this.level = level;
		this.faculty = faculty;
		this.department = department;
		this.speciality = speciality;
		this.laboratory = laboratory;
		this.displayName = (firstName + " " + lastName).trim();
	}

	public String getFirstName() {
		return firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public String getPhone() {
		return phone;
	}

	public String getStatus() {
		return status;
	}

	public String getLevel() {
		return level;
	}

	public String getFaculty() {
		return faculty;
	}

	public String getDepartment() {
		return department;
	}

	public String getSpeciality() {
		return speciality;
	}

	public String getLaboratory() {
		return laboratory;
	}
}
