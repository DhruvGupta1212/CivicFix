package com.civicfix.report;

import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

	private final AdminReportService adminReportService;

	public AdminReportController(AdminReportService adminReportService) {
		this.adminReportService = adminReportService;
	}

	@GetMapping
	public AdminReportListResponse getReports(@AuthenticationPrincipal Jwt jwt) {
		return adminReportService.getReports(citizenId(jwt));
	}

	@GetMapping("/staff")
	public java.util.List<StaffSummaryResponse> getStaff(@AuthenticationPrincipal Jwt jwt) {
		return adminReportService.getStaff(citizenId(jwt));
	}

	@GetMapping("/{reportId}")
	public AdminReportDetailsResponse getReport(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId) {
		return adminReportService.getReport(citizenId(jwt), reportId);
	}

	@PatchMapping("/{reportId}")
	public AdminReportDetailsResponse updateReport(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@Valid @RequestBody AdminReportUpdateRequest request) {
		return adminReportService.updateReport(citizenId(jwt), reportId, request);
	}

	@PostMapping("/{reportId}/activities")
	public AdminReportDetailsResponse addActivity(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@Valid @RequestBody AdminReportActivityRequest request) {
		return adminReportService.addActivity(citizenId(jwt), reportId, request);
	}

	@PostMapping(value = "/{reportId}/resolve", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public AdminReportDetailsResponse resolveReport(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@RequestParam String message,
			@RequestParam(required = false) String assignedTeam,
			@RequestParam(required = false) String assignedStaffId,
			@RequestParam MultipartFile photo) {
		return adminReportService.resolveReport(
				citizenId(jwt), reportId, message, assignedTeam, assignedStaffId, photo);
	}

	@GetMapping("/{reportId}/photos/{photoId}")
	public ResponseEntity<byte[]> getPhoto(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@PathVariable String photoId) {
		PhotoStorageService.StoredImage image = adminReportService.getPhoto(
				citizenId(jwt),
				reportId,
				photoId);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.contentType()))
				.body(image.content());
	}

	@GetMapping("/{reportId}/activities/{activityId}/photo")
	public ResponseEntity<byte[]> getActivityPhoto(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String reportId,
			@PathVariable String activityId) {
		PhotoStorageService.StoredImage image = adminReportService.getActivityPhoto(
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
