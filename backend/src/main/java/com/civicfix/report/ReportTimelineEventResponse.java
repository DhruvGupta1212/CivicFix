package com.civicfix.report;

import java.time.Instant;

public record ReportTimelineEventResponse(
		String key,
		Instant date,
		String message,
		String visibility,
		String actorPhoneNumber,
		String photoUrl) {
}
