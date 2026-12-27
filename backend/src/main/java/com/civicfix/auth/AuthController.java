package com.civicfix.auth;

import java.time.Duration;
import java.util.UUID;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.civicfix.config.CookieBearerTokenResolver;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private static final Duration SESSION_DURATION = Duration.ofHours(12);

	private final AuthService authService;
	private final boolean secureCookie;
	private final String sameSite;

	public AuthController(
			AuthService authService,
			@Value("${civicfix.auth.cookie-secure}") boolean secureCookie,
			@Value("${civicfix.auth.cookie-same-site}") String sameSite) {
		this.authService = authService;
		this.secureCookie = secureCookie;
		this.sameSite = sameSite;
	}

	@PostMapping("/otp/request")
	public ResponseEntity<OtpRequestResponse> requestOtp(@Valid @RequestBody OtpRequest request) {
		return ResponseEntity.accepted().body(authService.requestOtp(request));
	}

	@PostMapping("/otp/verify")
	public AuthResponse verifyOtp(
			@Valid @RequestBody OtpVerificationRequest request,
			HttpServletResponse response) {
		AuthService.AuthResult result = authService.verifyOtp(request);
		response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie(result.token(), SESSION_DURATION).toString());
		return new AuthResponse(CitizenResponse.from(result.citizen()));
	}

	@GetMapping("/session")
	public AuthResponse getSession(@AuthenticationPrincipal Jwt jwt) {
		Citizen citizen = authService.findCitizen(UUID.fromString(jwt.getSubject()));
		return new AuthResponse(CitizenResponse.from(citizen));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletResponse response) {
		response.addHeader(
				HttpHeaders.SET_COOKIE,
				sessionCookie("", Duration.ZERO).toString());
		return ResponseEntity.noContent().build();
	}

	private ResponseCookie sessionCookie(String token, Duration maxAge) {
		return ResponseCookie.from(CookieBearerTokenResolver.COOKIE_NAME, token)
				.httpOnly(true)
				.secure(secureCookie)
				.sameSite(sameSite)
				.path("/")
				.maxAge(maxAge)
				.build();
	}
}
