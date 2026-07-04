package com.sufi.getkiver.config;

import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.ProviderUserRole;
import com.sufi.getkiver.repository.ProviderUserRepository;
import com.sufi.getkiver.util.PhoneNumberUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements CommandLineRunner {

	private final ProviderUserRepository providerUserRepository;

	@Value("${ADMIN_PHONE:}")
	private String adminPhone;

	@Override
	public void run(String... args) {
		String phone = PhoneNumberUtils.pickPrimaryPhone(adminPhone);
		if (phone == null) {
			return;
		}
		providerUserRepository.findByPhone(phone).ifPresentOrElse(user -> {
			user.setRole(ProviderUserRole.ADMIN);
			user.setPhoneVerified(true);
			providerUserRepository.save(user);
		}, () -> providerUserRepository.save(ProviderUser.builder()
				.phone(phone)
				.name("Admin")
				.phoneVerified(true)
				.role(ProviderUserRole.ADMIN)
				.build()));
	}
}
