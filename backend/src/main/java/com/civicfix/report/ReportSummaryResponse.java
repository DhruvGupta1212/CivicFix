package com.civicfix.report;

import java.time.Instant;

public record ReportSummaryResponse(
		String reportId,
		String category,
		String description,
		String location,
		String status,
		Instant createdAt,
		Instant updatedAt) {
}
