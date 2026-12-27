package com.civicfix.auth;

public interface SmsSender {

	void sendOtp(String phoneNumber, String code);

	default boolean isDevelopmentOnly() {
		return false;
	}
}
