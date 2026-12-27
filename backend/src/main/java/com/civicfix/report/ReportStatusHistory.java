package com.civicfix.report;

import java.time.Instant;
import java.util.UUID;

import com.civicfix.auth.Citizen;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "report_status_history")
public class ReportStatusHistory {

	@Id
	@GeneratedValue
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "report_id", nullable = false)
	private CivicReport report;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReportStatus status;

	@Column(length = 500)
	private String message;

	@Column(name = "event_type", nullable = false, length = 32)
	private String eventType = "STATUS_CHANGED";

	@Column(nullable = false, length = 16)
	private String visibility = "PUBLIC";

	@Column(name = "photo_storage_key", unique = true, length = 80)
	private String photoStorageKey;

	@Column(name = "photo_content_type", length = 32)
	private String photoContentType;

	@Column(name = "photo_file_size")
	private Long photoFileSize;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "changed_by")
	private Citizen changedBy;

	@Column(nullable = false, updatable = false)
	private Instant changedAt;

	protected ReportStatusHistory() {
	}

	public ReportStatusHistory(ReportStatus status, String message, Citizen changedBy) {
		this.status = status;
		this.message = message;
		this.changedBy = changedBy;
	}

	public ReportStatusHistory(
			ReportStatus status,
			String message,
			Citizen changedBy,
			String eventType,
			String visibility,
			PhotoStorageService.StoredPhoto photo) {
		this(status, message, changedBy);
		this.eventType = eventType;
		this.visibility = visibility;
		if (photo != null) {
			this.photoStorageKey = photo.storageKey();
			this.photoContentType = photo.contentType();
			this.photoFileSize = photo.fileSize();
		}
	}

	@PrePersist
	void setChangedAt() {
		changedAt = Instant.now();
	}

	void setReport(CivicReport report) {
		this.report = report;
	}

	public UUID getId() {
		return id;
	}

	public ReportStatus getStatus() {
		return status;
	}

	public String getMessage() {
		return message;
	}

	public Instant getChangedAt() {
		return changedAt;
	}

	public String getEventType() {
		return eventType;
	}

	public String getVisibility() {
		return visibility;
	}

	public String getPhotoStorageKey() {
		return photoStorageKey;
	}

	public String getPhotoContentType() {
		return photoContentType;
	}

	public Long getPhotoFileSize() {
		return photoFileSize;
	}

	public Citizen getChangedBy() {
		return changedBy;
	}
}
