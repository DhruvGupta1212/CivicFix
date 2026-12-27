package com.civicfix.report;

import java.util.List;

public record ReportListResponse(List<ReportSummaryResponse> reports) {
}
