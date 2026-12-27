package com.civicfix.auth;

import org.springframework.http.HttpStatus;

import com.civicfix.common.ApiException;

public class DisabledSmsSender implements SmsSender {

	@Override
	public void sendOtp(String phoneNumber, String code) {
		throw new ApiException(
				HttpStatus.SERVICE_UNAVAILABLE,
				"sms_provider_not_configured",
				"OTP delivery is unavailable until an SMS provider is configured.");
	}
}
