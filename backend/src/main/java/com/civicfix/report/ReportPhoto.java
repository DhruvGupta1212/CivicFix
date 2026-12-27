package com.civicfix.report;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "report_photos")
public class ReportPhoto {

	@Id
	@GeneratedValue
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "report_id", nullable = false)
	private CivicReport report;

	@Column(nullable = false, unique = true, length = 80)
	private String storageKey;

	@Column(nullable = false, length = 32)
	private String contentType;

	@Column(nullable = false)
	private long fileSize;

	@Column(nullable = false)
	private int sortOrder;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected ReportPhoto() {
	}

	public ReportPhoto(String storageKey, String contentType, long fileSize, int sortOrder) {
		this.storageKey = storageKey;
		this.contentType = contentType;
		this.fileSize = fileSize;
		this.sortOrder = sortOrder;
	}

	@PrePersist
	void setCreatedAt() {
		createdAt = Instant.now();
	}

	void setReport(CivicReport report) {
		this.report = report;
	}

	public UUID getId() {
		return id;
	}

	public CivicReport getReport() {
		return report;
	}

	public String getStorageKey() {
		return storageKey;
	}

	public String getContentType() {
		return contentType;
	}

	public long getFileSize() {
		return fileSize;
	}

	public int getSortOrder() {
		return sortOrder;
	}
}
