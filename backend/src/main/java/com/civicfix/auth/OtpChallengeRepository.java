package com.civicfix.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtpChallengeRepository extends JpaRepository<OtpChallenge, UUID> {

	long countByPhoneNumberAndCreatedAtAfter(String phoneNumber, Instant createdAfter);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select challenge from OtpChallenge challenge where challenge.id = :id")
	Optional<OtpChallenge> findByIdForUpdate(@Param("id") UUID id);
}
