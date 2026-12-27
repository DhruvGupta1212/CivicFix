package com.civicfix.auth;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.civicfix.common.ApiException;

@Service
public class AuthService {

	private static final int OTP_LIFETIME_MINUTES = 5;
	private static final int MAX_REQUESTS_PER_HOUR = 5;

	private final CitizenRepository citizenRepository;
	private final OtpChallengeRepository challengeRepository;
	private final SmsSender smsSender;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final SecureRandom secureRandom = new SecureRandom();

	public AuthService(
			CitizenRepository citizenRepository,
			OtpChallengeRepository challengeRepository,
			SmsSender smsSender,
			PasswordEncoder passwordEncoder,
			JwtTokenService jwtTokenService) {
		this.citizenRepository = citizenRepository;
		this.challengeRepository = challengeRepository;
		this.smsSender = smsSender;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenService = jwtTokenService;
	}

	@Transactional
	public OtpRequestResponse requestOtp(OtpRequest request) {
		AuthPurpose purpose = parsePurpose(request.purpose());
		boolean existingAccount = citizenRepository.existsByPhoneNumber(request.phoneNumber());
		if (purpose == AuthPurpose.SIGNUP && existingAccount) {
			throw new ApiException(HttpStatus.CONFLICT, "account_exists", "An account already exists.");
		}
		if (purpose == AuthPurpose.LOGIN && !existingAccount) {
			throw new ApiException(HttpStatus.NOT_FOUND, "account_not_found", "No account exists for this number.");
		}

		Instant now = Instant.now();
		if (challengeRepository.countByPhoneNumberAndCreatedAtAfter(
				request.phoneNumber(), now.minus(1, ChronoUnit.HOURS)) >= MAX_REQUESTS_PER_HOUR) {
			throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "rate_limited", "Too many OTP requests.");
		}

		String language = request.preferredLanguage() == null
				? "en"
				: request.preferredLanguage();
		String code = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
		smsSender.sendOtp(request.phoneNumber(), code);

		OtpChallenge challenge = new OtpChallenge(
				request.phoneNumber(),
				purpose,
				passwordEncoder.encode(code),
				language,
				now,
				now.plus(OTP_LIFETIME_MINUTES, ChronoUnit.MINUTES));
		challengeRepository.save(challenge);
		return new OtpRequestResponse(challenge.getId().toString(), smsSender.isDevelopmentOnly());
	}

	@Transactional(noRollbackFor = ApiException.class)
	public AuthResult verifyOtp(OtpVerificationRequest request) {
		UUID challengeId;
		try {
			challengeId = UUID.fromString(request.challengeId());
		} catch (IllegalArgumentException exception) {
			throw invalidOtp();
		}

		OtpChallenge challenge = challengeRepository.findByIdForUpdate(challengeId)
				.orElseThrow(AuthService::invalidOtp);
		AuthPurpose purpose = parsePurpose(request.purpose());
		Instant now = Instant.now();

		if (!challenge.getPhoneNumber().equals(request.phoneNumber())
				|| challenge.getPurpose() != purpose
				|| challenge.isExpired(now)
				|| challenge.isConsumed()
				|| challenge.hasTooManyAttempts()) {
			throw invalidOtp();
		}

		if (!passwordEncoder.matches(request.code(), challenge.getCodeHash())) {
			challenge.recordFailedAttempt();
			throw invalidOtp();
		}

		Citizen citizen;
		if (purpose == AuthPurpose.SIGNUP) {
			if (citizenRepository.existsByPhoneNumber(request.phoneNumber())) {
				throw new ApiException(HttpStatus.CONFLICT, "account_exists", "An account already exists.");
			}
			citizen = citizenRepository.save(
					new Citizen(request.phoneNumber(), challenge.getPreferredLanguage()));
		} else {
			citizen = citizenRepository.findByPhoneNumber(request.phoneNumber())
					.orElseThrow(AuthService::invalidOtp);
		}

		challenge.consume(now);
		return new AuthResult(citizen, jwtTokenService.createToken(citizen));
	}

	@Transactional(readOnly = true)
	public Citizen findCitizen(UUID id) {
		return citizenRepository.findById(id)
				.orElseThrow(AuthService::invalidOtp);
	}

	private static AuthPurpose parsePurpose(String purpose) {
		try {
			return AuthPurpose.valueOf(purpose.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_purpose", "Choose signup or login.");
		}
	}

	private static ApiException invalidOtp() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "invalid_otp", "The code is incorrect or expired.");
	}

	public record AuthResult(Citizen citizen, String token) {
	}
}
