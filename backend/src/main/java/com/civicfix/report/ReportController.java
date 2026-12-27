package com.civicfix.report;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

	private final ReportService reportService;

	public ReportController(ReportService reportService) {
		this.reportService = reportService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ReportResponse submit(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam String category,
			@RequestParam String description,
			@RequestParam String location,
			@RequestParam double latitude,
			@RequestParam double longitude,
			@RequestParam double accuracy,
			@RequestParam(value = "photos", required = false) List<MultipartFile> photos) {
		return reportService.create(
				citizenId(jwt),
				category,
				description,
				location,
				latitude,
				longitude,
				accuracy,
				photos);
	}

	@GetMapping
	public ReportListResponse getMyReports(@AuthenticationPrincipal Jwt jwt) {
		return reportService.getMyReports(citizenId(jwt));
	}

	@GetMapping("/{reportId}")
	public ReportDetailsResponse getReport(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId) {
		return reportService.getReport(citizenId(jwt), reportId);
	}

	@GetMapping("/{reportId}/photos/{photoId}")
	public ResponseEntity<byte[]> getPhoto(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@PathVariable String photoId) {
		PhotoStorageService.StoredImage image = reportService.getPhoto(citizenId(jwt), reportId, photoId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.contentType()))
				.body(image.content());
	}

	@GetMapping("/{reportId}/activities/{activityId}/photo")
	public ResponseEntity<byte[]> getActivityPhoto(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@PathVariable String activityId) {
		PhotoStorageService.StoredImage image = reportService.getActivityPhoto(
				citizenId(jwt), reportId, activityId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.contentType()))
				.body(image.content());
	}

	private static UUID citizenId(Jwt jwt) {
		try {
			return UUID.fromString(jwt.getSubject());
		} catch (IllegalArgumentException exception) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid session.");
		}
	}
}
