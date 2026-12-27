package com.civicfix.auth;

public record CitizenResponse(String id, String phoneNumber, String preferredLanguage, String role) {

	public static CitizenResponse from(Citizen citizen) {
		return new CitizenResponse(
				citizen.getId().toString(),
				citizen.getPhoneNumber(),
				citizen.getPreferredLanguage(),
				citizen.getRole().name());
	}
}
