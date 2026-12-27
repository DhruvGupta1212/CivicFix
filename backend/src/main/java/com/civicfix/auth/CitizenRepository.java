package com.civicfix.auth;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CitizenRepository extends JpaRepository<Citizen, UUID> {

	boolean existsByPhoneNumber(String phoneNumber);

	Optional<Citizen> findByPhoneNumber(String phoneNumber);

	List<Citizen> findAllByRoleOrderByPhoneNumber(CitizenRole role);
}
