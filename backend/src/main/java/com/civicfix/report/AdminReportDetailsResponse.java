package com.civicfix.report;

import java.time.Instant;
import java.util.List;

public record AdminReportDetailsResponse(
		String reportId,
		String category,
		String description,
		String location,
		String status,
		String assignedTeam,
		String assignedStaffId,
		String assignedStaffPhoneNumber,
		String citizenPhoneNumber,
		double latitude,
		double longitude,
		double accuracy,
		Instant createdAt,
		Instant updatedAt,
		List<ReportPhotoResponse> photos,
		List<ReportTimelineEventResponse> timeline) {
}
