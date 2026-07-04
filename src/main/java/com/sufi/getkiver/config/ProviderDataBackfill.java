package com.sufi.getkiver.config;

import com.sufi.getkiver.entity.AvailabilityStatus;
import com.sufi.getkiver.entity.ProviderSource;
import com.sufi.getkiver.entity.ServiceProvider;
import com.sufi.getkiver.entity.VerificationStatus;
import com.sufi.getkiver.repository.ServiceProviderRepository;
import com.sufi.getkiver.util.PhoneNumberUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
@RequiredArgsConstructor
public class ProviderDataBackfill implements CommandLineRunner {

	private final ServiceProviderRepository serviceProviderRepository;

	@Override
	@Transactional
	public void run(String... args) {
		for (ServiceProvider provider : serviceProviderRepository.findAll()) {
			if (provider.getSource() == null) {
				provider.setSource(ProviderSource.OSM);
			}
			if (provider.getVerificationStatus() == null) {
				provider.setVerificationStatus(VerificationStatus.PENDING);
			}
			if (provider.getAvailabilityStatus() == null) {
				provider.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
			}
			String primaryPhone = PhoneNumberUtils.pickPrimaryPhone(provider.getPrimaryPhone());
			if (primaryPhone == null || !primaryPhone.equals(provider.getPrimaryPhone())) {
				provider.setPrimaryPhone(primaryPhone);
			}
			provider.setActive(true);
		}
	}
}
