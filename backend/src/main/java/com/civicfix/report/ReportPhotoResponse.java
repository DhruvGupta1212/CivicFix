package com.civicfix.report;

public record ReportPhotoResponse(
		String photoId,
		String url,
		String contentType,
		long fileSize) {
}
