package com.sufi.getkiver.service;

import com.sufi.getkiver.entity.OtpPurpose;
import com.sufi.getkiver.entity.OtpVerification;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.repository.OtpVerificationRepository;
import com.sufi.getkiver.util.PhoneNumberUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

	private static final int MAX_OTP_REQUESTS_PER_HOUR = 5;
	private static final int MAX_IP_REQUESTS_PER_HOUR = 30;
	private static final int MAX_ATTEMPTS = 5;

	private final OtpVerificationRepository otpVerificationRepository;
	private final PasswordEncoder passwordEncoder;
	private final SecureRandom secureRandom = new SecureRandom();

	@Value("${app.otp.expiration-minutes:5}")
	private long expirationMinutes;

	@Value("${app.otp.dev-log:true}")
	private boolean devLogOtp;

	@Transactional
	public void sendOtp(String rawPhone, OtpPurpose purpose, String requestIp) {
		String phone = normalizePhone(rawPhone);
		LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
		if (otpVerificationRepository.countByPhoneAndCreatedAtAfter(phone, oneHourAgo) >= MAX_OTP_REQUESTS_PER_HOUR) {
			throw new BadRequestException("Too many OTP requests for this phone. Please try later.");
		}
		if (requestIp != null && otpVerificationRepository.countByRequestIpAndCreatedAtAfter(requestIp, oneHourAgo) >= MAX_IP_REQUESTS_PER_HOUR) {
			throw new BadRequestException("Too many OTP requests from this device. Please try later.");
		}

		String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
		otpVerificationRepository.save(OtpVerification.builder()
				.phone(phone)
				.otpHash(passwordEncoder.encode(otp))
				.purpose(purpose)
				.expiresAt(LocalDateTime.now().plusMinutes(expirationMinutes))
				.requestIp(requestIp)
				.build());

		if (devLogOtp) {
			log.info("Development OTP for {} / {} is {}", phone, purpose, otp);
		}
	}

	@Transactional
	public void verifyOtp(String rawPhone, String otp, OtpPurpose purpose) {
		String phone = normalizePhone(rawPhone);
		OtpVerification verification = otpVerificationRepository.findTopByPhoneAndPurposeOrderByCreatedAtDesc(phone, purpose)
				.orElseThrow(() -> new BadRequestException("OTP not found. Please request a new OTP."));
		if (verification.isVerified()) {
			return;
		}
		if (verification.getExpiresAt().isBefore(LocalDateTime.now())) {
			throw new BadRequestException("OTP expired. Please request a new OTP.");
		}
		if (verification.getAttemptCount() >= MAX_ATTEMPTS) {
			throw new BadRequestException("Too many invalid OTP attempts.");
		}
		verification.setAttemptCount(verification.getAttemptCount() + 1);
		if (!passwordEncoder.matches(otp, verification.getOtpHash())) {
			throw new BadRequestException("Invalid OTP.");
		}
		verification.setVerified(true);
	}

	public void requireVerified(String rawPhone, OtpPurpose purpose) {
		String phone = normalizePhone(rawPhone);
		boolean verified = otpVerificationRepository.findByPhoneAndPurposeAndVerifiedTrue(phone, purpose).stream()
				.anyMatch(otp -> otp.getExpiresAt().isAfter(LocalDateTime.now().minusHours(2)));
		if (!verified) {
			throw new BadRequestException("Please verify mobile number with OTP first.");
		}
	}

	public String normalizePhone(String rawPhone) {
		String phone = PhoneNumberUtils.pickPrimaryPhone(rawPhone);
		if (phone == null) {
			throw new BadRequestException("Enter a valid mobile number.");
		}
		return phone;
	}
}
