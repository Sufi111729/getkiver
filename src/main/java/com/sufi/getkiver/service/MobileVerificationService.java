package com.sufi.getkiver.service;

import com.sufi.getkiver.dto.partner.MobileVerificationDtos;
import com.sufi.getkiver.entity.MobileVerificationRequest;
import com.sufi.getkiver.entity.MobileVerificationStatus;
import com.sufi.getkiver.entity.ProviderRegistrationSession;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.exception.NotFoundException;
import com.sufi.getkiver.repository.MobileVerificationRequestRepository;
import com.sufi.getkiver.repository.ProviderRegistrationSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MobileVerificationService {

	private static final Set<MobileVerificationStatus> ACTIVE_STATUSES = Set.of(
			MobileVerificationStatus.PENDING,
			MobileVerificationStatus.MESSAGE_SENT
	);
	private static final int CODE_EXPIRY_MINUTES = 30;
	private static final int REGENERATE_COOLDOWN_MINUTES = 2;

	private final MobileVerificationRequestRepository requestRepository;
	private final ProviderRegistrationSessionRepository sessionRepository;
	private final SecureRandom secureRandom = new SecureRandom();

	@Value("${app.business-whatsapp-number:${BUSINESS_WHATSAPP_NUMBER:919999999999}}")
	private String businessWhatsappNumber;

	@Transactional
	public MobileVerificationDtos.WhatsAppVerificationResponse createRequest(MobileVerificationDtos.CreateWhatsAppRequest request) {
		String phoneNumber = normalizeIndianPhone(request.phoneNumber());
		LocalDateTime now = LocalDateTime.now();
		expireOldRequests(phoneNumber, now);

		requestRepository.findTopByPhoneNumberOrderByCreatedAtDesc(phoneNumber).ifPresent(last -> {
			if (last.getCreatedAt().isAfter(now.minusMinutes(REGENERATE_COOLDOWN_MINUTES))) {
				throw new BadRequestException("Please wait 2 minutes before requesting a new verification code.");
			}
		});
		if (requestRepository.existsByPhoneNumberAndStatusInAndExpiresAtAfter(phoneNumber, ACTIVE_STATUSES, now)) {
			throw new BadRequestException("A mobile verification request is already active for this phone.");
		}

		ProviderRegistrationSession session = sessionRepository.save(ProviderRegistrationSession.builder()
				.phoneNumber(phoneNumber)
				.mobileVerified(false)
				.build());
		MobileVerificationRequest saved = requestRepository.save(MobileVerificationRequest.builder()
				.phoneNumber(phoneNumber)
				.verificationCode(generateCode())
				.status(MobileVerificationStatus.PENDING)
				.expiresAt(now.plusMinutes(CODE_EXPIRY_MINUTES))
				.providerRegistrationSession(session)
				.build());
		return toWhatsAppResponse(saved);
	}

	@Transactional
	public MobileVerificationDtos.VerificationStatusResponse markMessageSent(Long requestId) {
		MobileVerificationRequest request = request(requestId);
		markExpiredIfNeeded(request);
		if (request.getStatus() == MobileVerificationStatus.EXPIRED) {
			return toStatusResponse(request, "Verification link expired. Please request a new verification code.");
		}
		if (request.getStatus() != MobileVerificationStatus.PENDING) {
			return toStatusResponse(request, statusMessage(request));
		}
		request.setStatus(MobileVerificationStatus.MESSAGE_SENT);
		return toStatusResponse(request, "Verification request submitted. We will verify your WhatsApp number shortly.");
	}

	@Transactional
	public MobileVerificationDtos.VerificationStatusResponse status(Long requestId) {
		MobileVerificationRequest request = request(requestId);
		markExpiredIfNeeded(request);
		return toStatusResponse(request, statusMessage(request));
	}

	public List<MobileVerificationDtos.AdminMobileVerificationRow> adminRows() {
		return requestRepository.findByStatusInOrderByCreatedAtDesc(List.of(
				MobileVerificationStatus.PENDING,
				MobileVerificationStatus.MESSAGE_SENT,
				MobileVerificationStatus.VERIFIED,
				MobileVerificationStatus.REJECTED,
				MobileVerificationStatus.EXPIRED
		)).stream()
				.map(this::toAdminRow)
				.toList();
	}

	@Transactional
	public MobileVerificationDtos.VerificationStatusResponse approve(Long requestId, Long adminId) {
		MobileVerificationRequest request = request(requestId);
		markExpiredIfNeeded(request);
		if (request.getStatus() == MobileVerificationStatus.EXPIRED) {
			throw new BadRequestException("Verification request is expired.");
		}
		request.setStatus(MobileVerificationStatus.VERIFIED);
		request.setVerifiedAt(LocalDateTime.now());
		request.setVerifiedByAdminId(adminId);
		request.setRejectionReason(null);
		request.getProviderRegistrationSession().setMobileVerified(true);
		return toStatusResponse(request, "Mobile verified. Fill business details.");
	}

	@Transactional
	public MobileVerificationDtos.VerificationStatusResponse reject(Long requestId, Long adminId, String reason) {
		MobileVerificationRequest request = request(requestId);
		request.setStatus(MobileVerificationStatus.REJECTED);
		request.setVerifiedByAdminId(adminId);
		request.setVerifiedAt(LocalDateTime.now());
		request.setRejectionReason(reason == null || reason.isBlank()
				? "Mobile verification could not be approved. Please verify using the same WhatsApp number entered in the form."
				: reason);
		request.getProviderRegistrationSession().setMobileVerified(false);
		return toStatusResponse(request, request.getRejectionReason());
	}

	public String normalizeIndianPhone(String rawPhone) {
		if (rawPhone == null) {
			throw new BadRequestException("Mobile number is required.");
		}
		String digits = rawPhone.replaceAll("\\D", "");
		if (digits.startsWith("91") && digits.length() == 12) {
			digits = digits.substring(2);
		}
		if (!digits.matches("[6-9]\\d{9}")) {
			throw new BadRequestException("Enter a valid 10 digit Indian mobile number starting with 6, 7, 8, or 9.");
		}
		return "+91" + digits;
	}

	private MobileVerificationRequest request(Long requestId) {
		return requestRepository.findById(requestId)
				.orElseThrow(() -> new NotFoundException("Mobile verification request not found"));
	}

	private void expireOldRequests(String phoneNumber, LocalDateTime now) {
		requestRepository.findTopByPhoneNumberOrderByCreatedAtDesc(phoneNumber)
				.filter(request -> ACTIVE_STATUSES.contains(request.getStatus()) && request.getExpiresAt().isBefore(now))
				.ifPresent(request -> request.setStatus(MobileVerificationStatus.EXPIRED));
	}

	private void markExpiredIfNeeded(MobileVerificationRequest request) {
		if (ACTIVE_STATUSES.contains(request.getStatus()) && request.getExpiresAt().isBefore(LocalDateTime.now())) {
			request.setStatus(MobileVerificationStatus.EXPIRED);
			request.getProviderRegistrationSession().setMobileVerified(false);
		}
	}

	private String generateCode() {
		String code;
		do {
			code = "FWT-" + String.format("%06d", secureRandom.nextInt(1_000_000));
		} while (requestRepository.findByVerificationCode(code).isPresent());
		return code;
	}

	private MobileVerificationDtos.WhatsAppVerificationResponse toWhatsAppResponse(MobileVerificationRequest request) {
		return new MobileVerificationDtos.WhatsAppVerificationResponse(
				request.getId(),
				request.getProviderRegistrationSession().getId(),
				request.getPhoneNumber(),
				request.getVerificationCode(),
				request.getStatus(),
				request.getExpiresAt(),
				whatsappUrl(request),
				"Please send the pre-filled WhatsApp message. Your mobile verification will be completed after admin review."
		);
	}

	private MobileVerificationDtos.VerificationStatusResponse toStatusResponse(MobileVerificationRequest request, String message) {
		return new MobileVerificationDtos.VerificationStatusResponse(
				request.getId(),
				request.getProviderRegistrationSession().getId(),
				request.getPhoneNumber(),
				request.getVerificationCode(),
				request.getStatus(),
				request.getExpiresAt(),
				request.getProviderRegistrationSession().isMobileVerified(),
				request.getRejectionReason(),
				message
		);
	}

	private MobileVerificationDtos.AdminMobileVerificationRow toAdminRow(MobileVerificationRequest request) {
		return new MobileVerificationDtos.AdminMobileVerificationRow(
				request.getId(),
				request.getPhoneNumber(),
				request.getVerificationCode(),
				request.getStatus(),
				request.getCreatedAt(),
				request.getExpiresAt(),
				request.getProviderRegistrationSession().getId(),
				request.getVerifiedAt(),
				request.getVerifiedByAdminId(),
				request.getRejectionReason()
		);
	}

	private String whatsappUrl(MobileVerificationRequest request) {
		String businessNumber = businessWhatsappNumber.replaceAll("\\D", "");
		String message = """
				Hello FileWalaTool,

				I want to verify my service provider account.

				Registered Mobile: %s
				Verification Code: %s
				""".formatted(request.getPhoneNumber(), request.getVerificationCode());
		return "https://wa.me/" + businessNumber + "?text=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
	}

	private String statusMessage(MobileVerificationRequest request) {
		return switch (request.getStatus()) {
			case PENDING, MESSAGE_SENT -> "WhatsApp verification pending. Please send the pre-filled message and wait for approval.";
			case VERIFIED -> "Mobile verified. Fill business details.";
			case REJECTED -> request.getRejectionReason() == null
					? "Mobile verification could not be approved. Please verify using the same WhatsApp number entered in the form."
					: request.getRejectionReason();
			case EXPIRED -> "Verification link expired. Please request a new verification code.";
		};
	}
}
