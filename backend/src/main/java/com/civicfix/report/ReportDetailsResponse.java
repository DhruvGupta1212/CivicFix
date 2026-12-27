package com.civicfix.report;

import java.time.Instant;
import java.util.List;

public record ReportDetailsResponse(
		String reportId,
		String category,
		String description,
		String location,
		String status,
		double latitude,
		double longitude,
		double accuracy,
		Instant createdAt,
		Instant updatedAt,
		List<ReportPhotoResponse> photos,
		List<ReportTimelineEventResponse> timeline) {
}
