package com.civicfix.report;

import java.time.Instant;

public record AdminReportSummaryResponse(
		String reportId,
		String category,
		String description,
		String location,
		String status,
		String assignedTeam,
		String assignedStaffId,
		String assignedStaffPhoneNumber,
		String citizenPhoneNumber,
		Instant createdAt,
		Instant updatedAt) {
}
