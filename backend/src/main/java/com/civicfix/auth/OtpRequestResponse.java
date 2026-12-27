package com.civicfix.auth;

public record OtpRequestResponse(String challengeId, boolean developmentMode) {
}
