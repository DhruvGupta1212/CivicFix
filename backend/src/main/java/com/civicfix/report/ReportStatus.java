package com.civicfix.report;

public enum ReportStatus {
	RECEIVED,
	IN_PROGRESS,
	RESOLVED;

	public String getApiValue() {
		return switch (this) {
			case RECEIVED -> "received";
			case IN_PROGRESS -> "inProgress";
			case RESOLVED -> "resolved";
		};
	}

	public String getTimelineKey() {
		return switch (this) {
			case RECEIVED -> "submitted";
			case IN_PROGRESS -> "inProgress";
			case RESOLVED -> "resolved";
		};
	}

	public static ReportStatus fromApiValue(String value) {
		return switch (value) {
			case "received" -> RECEIVED;
			case "inProgress" -> IN_PROGRESS;
			case "resolved" -> RESOLVED;
			default -> null;
		};
	}
}
