package com.sufi.getkiver.service;

import com.sufi.getkiver.dto.partner.AuthDtos;
import com.sufi.getkiver.entity.OtpPurpose;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.ProviderUserRole;
import com.sufi.getkiver.repository.ProviderUserRepository;
import com.sufi.getkiver.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProviderAuthService {

	private final OtpService otpService;
	private final ProviderUserRepository providerUserRepository;
	private final JwtService jwtService;

	public void sendOtp(AuthDtos.SendOtpRequest request, String requestIp) {
		otpService.sendOtp(request.phone(), request.purpose(), requestIp);
	}

	public void verifyOtp(AuthDtos.VerifyOtpRequest request) {
		otpService.verifyOtp(request.phone(), request.otp(), request.purpose());
	}

	@Transactional
	public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
		otpService.verifyOtp(request.phone(), request.otp(), OtpPurpose.LOGIN_PROVIDER);
		String phone = otpService.normalizePhone(request.phone());
		ProviderUser user = providerUserRepository.findByPhone(phone)
				.orElseGet(() -> providerUserRepository.save(ProviderUser.builder()
						.phone(phone)
						.phoneVerified(true)
						.role(ProviderUserRole.TECHNICIAN)
						.build()));
		user.setPhoneVerified(true);
		String token = jwtService.createToken(user);
		return new AuthDtos.AuthResponse(token, user.getId(), user.getRole().name(), user.getPhone());
	}
}
