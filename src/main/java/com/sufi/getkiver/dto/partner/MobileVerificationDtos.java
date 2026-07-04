package com.sufi.getkiver.dto.partner;

import com.sufi.getkiver.entity.MobileVerificationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public final class MobileVerificationDtos {

	private MobileVerificationDtos() {
	}

	public record CreateWhatsAppRequest(
			@NotBlank String phoneNumber
	) {
	}

	public record MarkMessageSentRequest(
			@NotNull Long requestId
	) {
	}

	public record WhatsAppVerificationResponse(
			Long requestId,
			Long providerRegistrationSessionId,
			String phoneNumber,
			String verificationCode,
			MobileVerificationStatus status,
			LocalDateTime expiresAt,
			String whatsappUrl,
			String message
	) {
	}

	public record VerificationStatusResponse(
			Long requestId,
			Long providerRegistrationSessionId,
			String phoneNumber,
			String verificationCode,
			MobileVerificationStatus status,
			LocalDateTime expiresAt,
			boolean mobileVerified,
			String rejectionReason,
			String message
	) {
	}

	public record AdminMobileVerificationRow(
			Long id,
			String phoneNumber,
			String verificationCode,
			MobileVerificationStatus status,
			LocalDateTime createdAt,
			LocalDateTime expiresAt,
			Long providerRegistrationSessionId,
			LocalDateTime verifiedAt,
			Long verifiedByAdminId,
			String rejectionReason
	) {
	}

	public record RejectRequest(
			String reason
	) {
	}
}
