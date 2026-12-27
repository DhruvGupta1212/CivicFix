package com.civicfix.report;

import java.util.List;
import java.util.UUID;

import com.civicfix.auth.Citizen;
import com.civicfix.auth.CitizenRepository;
import com.civicfix.auth.CitizenRole;
import com.civicfix.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AdminReportService {

	private final CitizenRepository citizenRepository;
	private final CivicReportRepository reportRepository;
	private final PhotoStorageService photoStorageService;

	public AdminReportService(
			CitizenRepository citizenRepository,
			CivicReportRepository reportRepository,
			PhotoStorageService photoStorageService) {
		this.citizenRepository = citizenRepository;
		this.reportRepository = reportRepository;
		this.photoStorageService = photoStorageService;
	}

	@Transactional(readOnly = true)
	public AdminReportListResponse getReports(UUID adminId) {
		requireAdmin(adminId);
		List<AdminReportSummaryResponse> reports = reportRepository.findAllByOrderByUpdatedAtDesc()
				.stream()
				.map(AdminReportService::toSummary)
				.toList();
		return new AdminReportListResponse(reports);
	}

	@Transactional(readOnly = true)
	public List<StaffSummaryResponse> getStaff(UUID adminId) {
		requireAdmin(adminId);
		return citizenRepository.findAllByRoleOrderByPhoneNumber(CitizenRole.STAFF).stream()
				.map(staff -> new StaffSummaryResponse(staff.getId().toString(), staff.getPhoneNumber()))
				.toList();
	}

	@Transactional(readOnly = true)
	public AdminReportDetailsResponse getReport(UUID adminId, String reportId) {
		requireAdmin(adminId);
		return toDetails(findReport(reportId));
	}

	@Transactional
	public AdminReportDetailsResponse updateReport(
			UUID adminId,
			String reportId,
			AdminReportUpdateRequest request) {
		Citizen admin = requireAdmin(adminId);
		CivicReport report = findReport(reportId);
		ReportStatus nextStatus = ReportStatus.fromApiValue(request.status());
		if (nextStatus == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_report_status", "Choose a valid report status.");
		}
		if (nextStatus == ReportStatus.RESOLVED && report.getStatus() != ReportStatus.RESOLVED) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"resolution_photo_required",
					"Attach a resolution photo and explanation before resolving this report.");
		}

		String assignedTeamValue = request.assignedTeam();
		ReportTeam nextTeam = assignedTeamValue == null || assignedTeamValue.isBlank()
				? null
				: ReportTeam.fromApiValue(assignedTeamValue);
		if (assignedTeamValue != null && !assignedTeamValue.isBlank() && nextTeam == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_assigned_team", "Choose a valid team.");
		}

		Citizen nextStaff = null;
		if (request.assignedStaffId() != null && !request.assignedStaffId().isBlank()) {
			try {
				nextStaff = citizenRepository.findById(UUID.fromString(request.assignedStaffId()))
						.filter(staff -> staff.getRole() == CitizenRole.STAFF)
						.orElseThrow(() -> new ApiException(
								HttpStatus.BAD_REQUEST,
								"invalid_assigned_staff",
								"Choose an active staff member."));
			} catch (IllegalArgumentException exception) {
				throw new ApiException(
						HttpStatus.BAD_REQUEST,
						"invalid_assigned_staff",
						"Choose an active staff member.");
			}
		}

		if (report.getStatus() != nextStatus) {
			report.updateStatus(nextStatus);
			report.addStatusEvent(new ReportStatusHistory(
					nextStatus,
					"Status updated by the administration.",
					admin,
					"STATUS_CHANGED",
					"PUBLIC",
					null));
		}
		if (report.getAssignedTeam() != nextTeam) {
			report.assignTeam(nextTeam);
			String message = nextTeam == null
					? "Report removed from its assigned team."
					: "Report assigned to the " + nextTeam.getValue() + " team.";
			report.addStatusEvent(new ReportStatusHistory(
					report.getStatus(), message, admin, "TEAM_ASSIGNED", "PUBLIC", null));
		}
		if (report.getAssignedStaff() != nextStaff) {
			report.assignStaff(nextStaff);
			String message = nextStaff == null
					? "Officer assignment removed."
					: "Assigned officer: " + nextStaff.getPhoneNumber() + ".";
			report.addStatusEvent(new ReportStatusHistory(
					report.getStatus(), message, admin, "OFFICER_ASSIGNED", "INTERNAL", null));
		}

		reportRepository.saveAndFlush(report);
		return toDetails(report);
	}

	@Transactional
	public AdminReportDetailsResponse addActivity(
			UUID adminId,
			String reportId,
			AdminReportActivityRequest request) {
		Citizen admin = requireAdmin(adminId);
		CivicReport report = findReport(reportId);
		String visibility = request.visibility().trim().toUpperCase();
		if (!visibility.equals("PUBLIC") && !visibility.equals("INTERNAL")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_visibility", "Choose public or internal.");
		}
		String message = request.message().trim();
		if (message.length() < 3 || message.length() > 1000) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"invalid_update",
					"An update must be between 3 and 1,000 characters.");
		}
		report.addStatusEvent(new ReportStatusHistory(
				report.getStatus(),
				message,
				admin,
				visibility.equals("PUBLIC") ? "PUBLIC_UPDATE" : "INTERNAL_NOTE",
				visibility,
				null));
		reportRepository.saveAndFlush(report);
		return toDetails(report);
	}

	@Transactional
	public AdminReportDetailsResponse resolveReport(
			UUID adminId,
			String reportId,
			String messageValue,
			String assignedTeamValue,
			String assignedStaffId,
			MultipartFile photo) {
		Citizen admin = requireAdmin(adminId);
		CivicReport report = findReport(reportId);
		String message = messageValue == null ? "" : messageValue.trim();
		if (message.length() < 3 || message.length() > 1000) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"invalid_resolution",
					"Explain the resolution in 3 to 1,000 characters.");
		}
		ReportTeam team = parseTeam(assignedTeamValue);
		Citizen staff = findStaff(assignedStaffId);
		PhotoStorageService.StoredPhoto storedPhoto = photoStorageService.storeOne(photo);
		try {
			ReportTeam previousTeam = report.getAssignedTeam();
			Citizen previousStaff = report.getAssignedStaff();
			report.assignTeam(team);
			report.assignStaff(staff);
			report.updateStatus(ReportStatus.RESOLVED);
			if (previousTeam != team) {
				report.addStatusEvent(new ReportStatusHistory(
						ReportStatus.RESOLVED,
						team == null ? "Report removed from its assigned team."
								: "Report assigned to the " + team.getValue() + " team.",
						admin,
						"TEAM_ASSIGNED",
						"PUBLIC",
						null));
			}
			if (previousStaff != staff) {
				report.addStatusEvent(new ReportStatusHistory(
						ReportStatus.RESOLVED,
						staff == null ? "Officer assignment removed."
								: "Assigned officer: " + staff.getPhoneNumber() + ".",
						admin,
						"OFFICER_ASSIGNED",
						"INTERNAL",
						null));
			}
			report.addStatusEvent(new ReportStatusHistory(
					ReportStatus.RESOLVED,
					message,
					admin,
					"RESOLUTION",
					"PUBLIC",
					storedPhoto));
			reportRepository.saveAndFlush(report);
			return toDetails(report);
		} catch (RuntimeException exception) {
			photoStorageService.deleteAll(List.of(storedPhoto));
			throw exception;
		}
	}

	@Transactional(readOnly = true)
	public PhotoStorageService.StoredImage getPhoto(UUID adminId, String reportId, String photoId) {
		requireAdmin(adminId);
		CivicReport report = findReport(reportId);
		UUID photoUuid = parseId(photoId);
		ReportPhoto photo = report.getPhotos().stream()
				.filter(candidate -> candidate.getId().equals(photoUuid))
				.findFirst()
				.orElseThrow(AdminReportService::notFound);
		return photoStorageService.load(photo.getStorageKey());
	}

	@Transactional(readOnly = true)
	public PhotoStorageService.StoredImage getActivityPhoto(UUID adminId, String reportId, String activityId) {
		requireAdmin(adminId);
		CivicReport report = findReport(reportId);
		ReportStatusHistory activity = findActivity(report, activityId);
		if (activity.getPhotoStorageKey() == null) {
			throw notFound();
		}
		return photoStorageService.load(activity.getPhotoStorageKey());
	}

	private Citizen requireAdmin(UUID adminId) {
		Citizen citizen = citizenRepository.findById(adminId)
				.orElseThrow(AdminReportService::forbidden);
		if (citizen.getRole() != CitizenRole.ADMIN && citizen.getRole() != CitizenRole.STAFF) {
			throw forbidden();
		}
		return citizen;
	}

	private CivicReport findReport(String reportId) {
		return reportRepository.findById(parseId(reportId))
				.orElseThrow(AdminReportService::notFound);
	}

	private static AdminReportSummaryResponse toSummary(CivicReport report) {
		return new AdminReportSummaryResponse(
				report.getId().toString(),
				report.getCategory().getValue(),
				report.getDescription(),
				report.getLocation(),
				report.getStatus().getApiValue(),
				report.getAssignedTeam() == null ? null : report.getAssignedTeam().getValue(),
				report.getAssignedStaff() == null ? null : report.getAssignedStaff().getId().toString(),
				report.getAssignedStaff() == null ? null : report.getAssignedStaff().getPhoneNumber(),
				report.getCitizen().getPhoneNumber(),
				report.getCreatedAt(),
				report.getUpdatedAt());
	}

	private static AdminReportDetailsResponse toDetails(CivicReport report) {
		String reportId = report.getId().toString();
		List<ReportPhotoResponse> photos = report.getPhotos().stream()
				.map(photo -> new ReportPhotoResponse(
						photo.getId().toString(),
						"/api/admin/reports/" + reportId + "/photos/" + photo.getId(),
						photo.getContentType(),
						photo.getFileSize()))
				.toList();
		List<ReportTimelineEventResponse> timeline = report.getStatusHistory().stream()
				.map(event -> timelineEvent(reportId, event, true))
				.toList();

		return new AdminReportDetailsResponse(
				reportId,
				report.getCategory().getValue(),
				report.getDescription(),
				report.getLocation(),
				report.getStatus().getApiValue(),
				report.getAssignedTeam() == null ? null : report.getAssignedTeam().getValue(),
				report.getAssignedStaff() == null ? null : report.getAssignedStaff().getId().toString(),
				report.getAssignedStaff() == null ? null : report.getAssignedStaff().getPhoneNumber(),
				report.getCitizen().getPhoneNumber(),
				report.getLatitude(),
				report.getLongitude(),
				report.getAccuracy(),
				report.getCreatedAt(),
				report.getUpdatedAt(),
				photos,
				timeline);
	}

	private static ReportTimelineEventResponse timelineEvent(
			String reportId,
			ReportStatusHistory event,
			boolean includeInternal) {
		String key = switch (event.getEventType()) {
			case "SUBMITTED" -> "submitted";
			case "RESOLUTION" -> "resolved";
			case "TEAM_ASSIGNED" -> "teamAssigned";
			case "OFFICER_ASSIGNED" -> "officerAssigned";
			case "PUBLIC_UPDATE" -> "publicUpdate";
			case "INTERNAL_NOTE" -> "internalNote";
			default -> event.getStatus().getTimelineKey();
		};
		String photoUrl = event.getPhotoStorageKey() == null
				? null
				: (includeInternal ? "/api/admin/reports/" : "/api/reports/") + reportId
						+ "/activities/" + event.getId() + "/photo";
		return new ReportTimelineEventResponse(
				key,
				event.getChangedAt(),
				event.getMessage(),
				event.getVisibility().toLowerCase(),
				includeInternal && event.getChangedBy() != null
						? event.getChangedBy().getPhoneNumber()
						: null,
				photoUrl);
	}

	private static ReportStatusHistory findActivity(CivicReport report, String activityId) {
		UUID activityUuid;
		try {
			activityUuid = UUID.fromString(activityId);
		} catch (IllegalArgumentException exception) {
			throw notFound();
		}
		return report.getStatusHistory().stream()
				.filter(event -> event.getId().equals(activityUuid))
				.findFirst()
				.orElseThrow(AdminReportService::notFound);
	}

	private ReportTeam parseTeam(String value) {
		ReportTeam team = value == null || value.isBlank() ? null : ReportTeam.fromApiValue(value);
		if (value != null && !value.isBlank() && team == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_assigned_team", "Choose a valid team.");
		}
		return team;
	}

	private Citizen findStaff(String staffId) {
		if (staffId == null || staffId.isBlank()) {
			return null;
		}
		try {
			return citizenRepository.findById(UUID.fromString(staffId))
					.filter(citizen -> citizen.getRole() == CitizenRole.STAFF)
					.orElseThrow(() -> new ApiException(
							HttpStatus.BAD_REQUEST, "invalid_assigned_staff", "Choose an active staff member."));
		} catch (IllegalArgumentException exception) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST, "invalid_assigned_staff", "Choose an active staff member.");
		}
	}

	private static UUID parseId(String value) {
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException exception) {
			throw notFound();
		}
	}

	private static ApiException forbidden() {
		return new ApiException(HttpStatus.FORBIDDEN, "admin_required", "Administrator access is required.");
	}

	private static ApiException notFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "report_not_found", "The report was not found.");
	}
}
