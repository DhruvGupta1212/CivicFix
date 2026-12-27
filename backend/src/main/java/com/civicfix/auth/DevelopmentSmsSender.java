package com.civicfix.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev & !prod")
public class DevelopmentSmsSender implements SmsSender {

	private static final Logger logger = LoggerFactory.getLogger(DevelopmentSmsSender.class);

	@Override
	public void sendOtp(String phoneNumber, String code) {
		String lastFourDigits = phoneNumber.substring(Math.max(0, phoneNumber.length() - 4));
		logger.info("[DEV ONLY] OTP for phone ending in {}: {}", lastFourDigits, code);
	}

	@Override
	public boolean isDevelopmentOnly() {
		return true;
	}
}
