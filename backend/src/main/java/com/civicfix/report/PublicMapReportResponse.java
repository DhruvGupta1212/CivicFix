package com.civicfix.report;

public record PublicMapReportResponse(
		String reportId,
		String category,
		String status,
		double latitude,
		double longitude) {
}
