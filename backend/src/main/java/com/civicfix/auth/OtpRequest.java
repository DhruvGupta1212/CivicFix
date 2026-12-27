package com.civicfix.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OtpRequest(
		@NotBlank
		@Pattern(regexp = "\\+91[6-9][0-9]{9}")
		String phoneNumber,
		@NotBlank
		@Pattern(regexp = "(?i)signup|login")
		String purpose,
		@Pattern(regexp = "en|hi")
		String preferredLanguage) {
}
