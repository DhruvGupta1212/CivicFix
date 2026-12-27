package com.civicfix.report;

import jakarta.validation.constraints.NotBlank;

public record AdminReportUpdateRequest(
		@NotBlank String status,
		String assignedTeam,
		String assignedStaffId) {
}
