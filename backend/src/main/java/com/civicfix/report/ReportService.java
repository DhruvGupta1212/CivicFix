package com.civicfix.report;

import java.util.List;
import java.util.UUID;

import com.civicfix.auth.Citizen;
import com.civicfix.auth.CitizenRepository;
import com.civicfix.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ReportService {

	private static final int MAX_PHOTOS = 5;

	private final CitizenRepository citizenRepository;
	private final CivicReportRepository reportRepository;
	private final PhotoStorageService photoStorageService;

	public ReportService(
			CitizenRepository citizenRepository,
			CivicReportRepository reportRepository,
			PhotoStorageService photoStorageService) {
		this.citizenRepository = citizenRepository;
		this.reportRepository = reportRepository;
		this.photoStorageService = photoStorageService;
	}

	@Transactional
	public ReportResponse create(
			UUID citizenId,
			String categoryValue,
			String descriptionValue,
			String locationValue,
			double latitude,
			double longitude,
			double accuracy,
			List<MultipartFile> photos) {
		ReportCategory category = ReportCategory.fromValue(categoryValue);
		if (category == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_category", "Choose a valid problem type.");
		}

		String description = descriptionValue == null ? "" : descriptionValue.trim();
		if (description.length() < 10 || description.length() > 1000) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"invalid_description",
					"Description must be 10 to 1,000 characters.");
		}

		String location = locationValue == null ? "" : locationValue.trim();
		if (location.length() < 4 || location.length() > 200) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"invalid_location",
					"Location must be 4 to 200 characters.");
		}

		validateCoordinates(latitude, longitude, accuracy);
		List<MultipartFile> requestedPhotos = photos == null ? List.of() : photos;
		if (requestedPhotos.size() > MAX_PHOTOS) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"too_many_photos",
					"Choose no more than five photos.");
		}

		Citizen citizen = citizenRepository.findById(citizenId)
				.orElseThrow(() -> new ApiException(
						HttpStatus.UNAUTHORIZED,
						"session_invalid",
						"Sign in again to submit a report."));
		List<PhotoStorageService.StoredPhoto> storedPhotos = photoStorageService.storeAll(requestedPhotos);

		CivicReport report = new CivicReport(
				citizen,
				category,
				description,
				location,
				latitude,
				longitude,
				accuracy);
		for (int index = 0; index < storedPhotos.size(); index++) {
			PhotoStorageService.StoredPhoto storedPhoto = storedPhotos.get(index);
			report.addPhoto(new ReportPhoto(
					storedPhoto.storageKey(),
					storedPhoto.contentType(),
					storedPhoto.fileSize(),
					index));
		}
		report.addStatusEvent(new ReportStatusHistory(
				ReportStatus.RECEIVED,
				"Report submitted",
				citizen,
				"SUBMITTED",
				"PUBLIC",
				null));

		try {
			reportRepository.saveAndFlush(report);
		} catch (RuntimeException exception) {
			photoStorageService.deleteAll(storedPhotos);
			throw exception;
		}

		return new ReportResponse(report.getId().toString());
	}

	@Transactional(readOnly = true)
	public ReportListResponse getMyReports(UUID citizenId) {
		List<ReportSummaryResponse> reports = reportRepository
				.findAllByCitizen_IdOrderByUpdatedAtDesc(citizenId)
				.stream()
				.map(ReportService::toSummary)
				.toList();
		return new ReportListResponse(reports);
	}

	@Transactional(readOnly = true)
	public ReportDetailsResponse getReport(UUID citizenId, String reportId) {
		CivicReport report = findOwnedReport(citizenId, reportId);
		String reportIdValue = report.getId().toString();
		List<ReportPhotoResponse> photos = report.getPhotos().stream()
				.map(photo -> new ReportPhotoResponse(
						photo.getId().toString(),
						"/api/reports/" + reportIdValue + "/photos/" + photo.getId(),
						photo.getContentType(),
						photo.getFileSize()))
				.toList();
		List<ReportTimelineEventResponse> timeline = report.getStatusHistory().stream()
				.filter(event -> event.getVisibility().equals("PUBLIC"))
				.map(event -> new ReportTimelineEventResponse(
						switch (event.getEventType()) {
							case "SUBMITTED" -> "submitted";
							case "RESOLUTION" -> "resolved";
							case "TEAM_ASSIGNED" -> "teamAssigned";
							case "PUBLIC_UPDATE" -> "publicUpdate";
							default -> event.getStatus().getTimelineKey();
						},
						event.getChangedAt(),
						event.getMessage(),
						"public",
						null,
						event.getPhotoStorageKey() == null ? null
								: "/api/reports/" + reportIdValue + "/activities/" + event.getId() + "/photo"))
				.toList();

		return new ReportDetailsResponse(
				reportIdValue,
				report.getCategory().getValue(),
				report.getDescription(),
				report.getLocation(),
				report.getStatus().getApiValue(),
				report.getLatitude(),
				report.getLongitude(),
				report.getAccuracy(),
				report.getCreatedAt(),
				report.getUpdatedAt(),
				photos,
				timeline);
	}

	@Transactional(readOnly = true)
	public PhotoStorageService.StoredImage getPhoto(UUID citizenId, String reportId, String photoId) {
		CivicReport report = findOwnedReport(citizenId, reportId);
		UUID photoUuid = parseId(photoId);
		ReportPhoto photo = report.getPhotos().stream()
				.filter(candidate -> candidate.getId().equals(photoUuid))
				.findFirst()
				.orElseThrow(ReportService::notFound);
		return photoStorageService.load(photo.getStorageKey());
	}

	@Transactional(readOnly = true)
	public PhotoStorageService.StoredImage getActivityPhoto(
			UUID citizenId,
			String reportId,
			String activityId) {
		CivicReport report = findOwnedReport(citizenId, reportId);
		UUID activityUuid = parseId(activityId);
		ReportStatusHistory activity = report.getStatusHistory().stream()
				.filter(candidate -> candidate.getId().equals(activityUuid))
				.findFirst()
				.orElseThrow(ReportService::notFound);
		if (!activity.getVisibility().equals("PUBLIC") || activity.getPhotoStorageKey() == null) {
			throw notFound();
		}
		return photoStorageService.load(activity.getPhotoStorageKey());
	}

	private CivicReport findOwnedReport(UUID citizenId, String reportId) {
		return reportRepository.findByIdAndCitizen_Id(parseId(reportId), citizenId)
				.orElseThrow(ReportService::notFound);
	}

	private static ReportSummaryResponse toSummary(CivicReport report) {
		return new ReportSummaryResponse(
				report.getId().toString(),
				report.getCategory().getValue(),
				report.getDescription(),
				report.getLocation(),
				report.getStatus().getApiValue(),
				report.getCreatedAt(),
				report.getUpdatedAt());
	}

	private static void validateCoordinates(double latitude, double longitude, double accuracy) {
		if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
				|| !Double.isFinite(longitude) || longitude < -180 || longitude > 180
				|| !Double.isFinite(accuracy) || accuracy <= 0) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"invalid_coordinates",
					"Provide a valid exact location and GPS accuracy.");
		}
	}

	private static UUID parseId(String value) {
		try {
			return UUID.fromString(value);
		} catch (IllegalArgumentException exception) {
			throw notFound();
		}
	}

	private static ApiException notFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "report_not_found", "The report was not found.");
	}
}
