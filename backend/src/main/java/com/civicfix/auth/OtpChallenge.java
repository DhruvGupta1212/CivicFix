package com.civicfix.auth;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "otp_challenges")
public class OtpChallenge {

	@Id
	@GeneratedValue
	private UUID id;

	@Column(nullable = false, length = 13)
	private String phoneNumber;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private AuthPurpose purpose;

	@Column(nullable = false, length = 100)
	private String codeHash;

	@Column(nullable = false, length = 2)
	private String preferredLanguage;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant expiresAt;

	@Column(nullable = false)
	private int failedAttempts;

	@Column
	private Instant consumedAt;

	protected OtpChallenge() {
	}

	public OtpChallenge(
			String phoneNumber,
			AuthPurpose purpose,
			String codeHash,
			String preferredLanguage,
			Instant createdAt,
			Instant expiresAt) {
		this.phoneNumber = phoneNumber;
		this.purpose = purpose;
		this.codeHash = codeHash;
		this.preferredLanguage = preferredLanguage;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
		this.failedAttempts = 0;
	}

	public boolean isExpired(Instant now) {
		return expiresAt.isBefore(now);
	}

	public boolean isConsumed() {
		return consumedAt != null;
	}

	public boolean hasTooManyAttempts() {
		return failedAttempts >= 5;
	}

	public void recordFailedAttempt() {
		failedAttempts++;
	}

	public void consume(Instant now) {
		consumedAt = now;
	}

	public UUID getId() {
		return id;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public AuthPurpose getPurpose() {
		return purpose;
	}

	public String getCodeHash() {
		return codeHash;
	}

	public String getPreferredLanguage() {
		return preferredLanguage;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
