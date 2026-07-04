package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.partner.AuthDtos;
import com.sufi.getkiver.service.ProviderAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/provider-auth")
@RequiredArgsConstructor
public class ProviderAuthController {

	private final ProviderAuthService providerAuthService;

	@PostMapping("/send-otp")
	public AuthDtos.OtpResponse sendOtp(@Valid @RequestBody AuthDtos.SendOtpRequest request, HttpServletRequest httpRequest) {
		providerAuthService.sendOtp(request, clientIp(httpRequest));
		return new AuthDtos.OtpResponse("OTP sent.");
	}

	@PostMapping("/verify-otp")
	public AuthDtos.OtpResponse verifyOtp(@Valid @RequestBody AuthDtos.VerifyOtpRequest request) {
		providerAuthService.verifyOtp(request);
		return new AuthDtos.OtpResponse("Mobile number verified.");
	}

	@PostMapping("/login")
	public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
		return providerAuthService.login(request);
	}

	@PostMapping("/logout")
	public AuthDtos.OtpResponse logout() {
		return new AuthDtos.OtpResponse("Logged out.");
	}

	private String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}
