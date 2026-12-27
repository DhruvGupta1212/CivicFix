package com.civicfix.report;

import java.util.List;

public record AdminReportListResponse(List<AdminReportSummaryResponse> reports) {
}
