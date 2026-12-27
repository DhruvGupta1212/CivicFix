package com.civicfix.report;

import java.util.List;

public record MapReportListResponse(
		List<PublicMapReportResponse> reports,
		boolean truncated) {
}
