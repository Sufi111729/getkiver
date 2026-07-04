package com.sufi.getkiver.dto;

public record ServiceProviderResponse(
		Long id,
		Long osmId,
		String osmType,
		String businessName,
		String serviceType,
		String address,
		Double latitude,
		Double longitude,
		String primaryPhone
) {
}
