package com.sufi.getkiver.dto.partner;

import com.sufi.getkiver.entity.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class AuthDtos {

	private AuthDtos() {
	}

	public record SendOtpRequest(
			@NotBlank String phone,
			@NotNull OtpPurpose purpose
	) {
	}

	public record VerifyOtpRequest(
			@NotBlank String phone,
			@NotBlank String otp,
			@NotNull OtpPurpose purpose
	) {
	}

	public record LoginRequest(
			@NotBlank String phone,
			@NotBlank String otp
	) {
	}

	public record AuthResponse(
			String token,
			Long userId,
			String role,
			String phone
	) {
	}

	public record OtpResponse(
			String message
	) {
	}
}
