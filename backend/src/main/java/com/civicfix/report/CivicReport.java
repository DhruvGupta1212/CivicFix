package com.civicfix.report;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.civicfix.auth.Citizen;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "civic_reports")
public class CivicReport {

	@Id
	@GeneratedValue
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "citizen_id", nullable = false)
	private Citizen citizen;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReportCategory category;

	@Column(nullable = false, length = 1000)
	private String description;

	@Column(nullable = false, length = 200)
	private String location;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	@Column(nullable = false)
	private double accuracy;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReportStatus status;

	@Enumerated(EnumType.STRING)
	@Column(name = "assigned_team", length = 20)
	private ReportTeam assignedTeam;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assigned_staff_id")
	private Citizen assignedStaff;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	@OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("sortOrder ASC")
	private List<ReportPhoto> photos = new ArrayList<>();

	@OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("changedAt ASC")
	private List<ReportStatusHistory> statusHistory = new ArrayList<>();

	protected CivicReport() {
	}

	public CivicReport(
			Citizen citizen,
			ReportCategory category,
			String description,
			String location,
			double latitude,
			double longitude,
			double accuracy) {
		this.citizen = citizen;
		this.category = category;
		this.description = description;
		this.location = location;
		this.latitude = latitude;
		this.longitude = longitude;
		this.accuracy = accuracy;
		this.status = ReportStatus.RECEIVED;
	}

	@PrePersist
	void setCreatedAt() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void setUpdatedAt() {
		updatedAt = Instant.now();
	}

	public void addPhoto(ReportPhoto photo) {
		photos.add(photo);
		photo.setReport(this);
	}

	public void addStatusEvent(ReportStatusHistory event) {
		statusHistory.add(event);
		event.setReport(this);
	}

	public UUID getId() {
		return id;
	}

	public Citizen getCitizen() {
		return citizen;
	}

	public ReportCategory getCategory() {
		return category;
	}

	public String getDescription() {
		return description;
	}

	public String getLocation() {
		return location;
	}

	public double getLatitude() {
		return latitude;
	}

	public double getLongitude() {
		return longitude;
	}

	public double getAccuracy() {
		return accuracy;
	}

	public ReportStatus getStatus() {
		return status;
	}

	public ReportTeam getAssignedTeam() {
		return assignedTeam;
	}

	public void updateStatus(ReportStatus status) {
		this.status = status;
	}

	public void assignTeam(ReportTeam assignedTeam) {
		this.assignedTeam = assignedTeam;
	}

	public void assignStaff(Citizen assignedStaff) {
		this.assignedStaff = assignedStaff;
	}

	public Citizen getAssignedStaff() {
		return assignedStaff;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public List<ReportPhoto> getPhotos() {
		return photos;
	}

	public List<ReportStatusHistory> getStatusHistory() {
		return statusHistory;
	}
}
