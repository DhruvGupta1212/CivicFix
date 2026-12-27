package com.civicfix.auth;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "citizens")
public class Citizen {

	@Id
	@GeneratedValue
	private UUID id;

	@Column(nullable = false, unique = true, length = 13)
	private String phoneNumber;

	@Column(nullable = false, length = 2)
	private String preferredLanguage;

	@Enumerated(EnumType.STRING)
	@Column(name = "account_role", nullable = false, length = 16)
	private CitizenRole role;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected Citizen() {
	}

	public Citizen(String phoneNumber, String preferredLanguage) {
		this.phoneNumber = phoneNumber;
		this.preferredLanguage = preferredLanguage;
		this.role = CitizenRole.CITIZEN;
	}

	@PrePersist
	void setCreatedAt() {
		createdAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public String getPreferredLanguage() {
		return preferredLanguage;
	}

	public CitizenRole getRole() {
		return role;
	}
}
