package com.civicfix.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.civicfix.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MapReportService {

	private static final int MAX_REPORTS = 500;

	private final CivicReportRepository reportRepository;

	public MapReportService(CivicReportRepository reportRepository) {
		this.reportRepository = reportRepository;
	}

	@Transactional(readOnly = true)
	public MapReportListResponse getPublicReports(double south, double west, double north, double east) {
		validateBounds(south, west, north, east);

		List<CivicReport> reports = reportRepository.findPublicMapReports(south, west, north, east);
		boolean truncated = reports.size() > MAX_REPORTS;
		List<PublicMapReportResponse> publicReports = reports.stream()
				.limit(MAX_REPORTS)
				.map(report -> new PublicMapReportResponse(
						report.getId().toString(),
						report.getCategory().getValue(),
						report.getStatus().getApiValue(),
						roundCoordinate(report.getLatitude()),
						roundCoordinate(report.getLongitude())))
				.toList();

		return new MapReportListResponse(publicReports, truncated);
	}

	private static void validateBounds(double south, double west, double north, double east) {
		if (!Double.isFinite(south) || !Double.isFinite(west)
				|| !Double.isFinite(north) || !Double.isFinite(east)
				|| south < -90 || north > 90 || west < -180 || east > 180
				|| south >= north || west >= east) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"invalid_map_bounds",
					"Provide a valid latitude and longitude viewport.");
		}
	}

	private static double roundCoordinate(double coordinate) {
		double rounded = BigDecimal.valueOf(coordinate)
				.setScale(3, RoundingMode.HALF_UP)
				.doubleValue();
		return rounded == 0 ? 0 : rounded;
	}
}
