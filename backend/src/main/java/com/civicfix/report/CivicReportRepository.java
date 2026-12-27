package com.civicfix.report;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CivicReportRepository extends JpaRepository<CivicReport, UUID> {

	List<CivicReport> findAllByCitizen_IdOrderByUpdatedAtDesc(UUID citizenId);

	Optional<CivicReport> findByIdAndCitizen_Id(UUID id, UUID citizenId);

	@EntityGraph(attributePaths = {"citizen", "assignedStaff"})
	List<CivicReport> findAllByOrderByUpdatedAtDesc();

	@Query(value = """
			SELECT *
			FROM civic_reports
			WHERE ROUND(latitude * 1000) / 1000.0 BETWEEN :south AND :north
				AND ROUND(longitude * 1000) / 1000.0 BETWEEN :west AND :east
			ORDER BY updated_at DESC
			LIMIT 501
			""", nativeQuery = true)
	List<CivicReport> findPublicMapReports(
			@Param("south") double south,
			@Param("west") double west,
			@Param("north") double north,
			@Param("east") double east);
}
