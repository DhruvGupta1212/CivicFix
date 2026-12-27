package com.civicfix.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpVerificationRequest(
		@NotBlank
		@Pattern(regexp = "[0-9a-fA-F-]{36}")
		String challengeId,
		@NotBlank
		@Pattern(regexp = "\\+91[6-9][0-9]{9}")
		String phoneNumber,
		@NotBlank
		@Pattern(regexp = "[0-9]{6}")
		String code,
		@NotBlank
		@Pattern(regexp = "(?i)signup|login")
		String purpose) {
}
