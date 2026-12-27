package com.civicfix.report;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/map")
public class MapReportController {

	private final MapReportService mapReportService;

	public MapReportController(MapReportService mapReportService) {
		this.mapReportService = mapReportService;
	}

	@GetMapping("/reports")
	public MapReportListResponse getReports(
			@RequestParam double south,
			@RequestParam double west,
			@RequestParam double north,
			@RequestParam double east) {
		return mapReportService.getPublicReports(south, west, north, east);
	}
}
