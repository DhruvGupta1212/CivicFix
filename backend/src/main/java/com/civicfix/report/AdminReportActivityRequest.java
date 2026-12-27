package com.civicfix.report;

import jakarta.validation.constraints.NotBlank;

public record AdminReportActivityRequest(
		@NotBlank String visibility,
		@NotBlank String message) {
}
