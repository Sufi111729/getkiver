package com.sufi.getkiver.dto;

public record SearchProviderResponse(
		Long id,
		Long osmId,
		String osmType,
		String name,
		String businessName,
		String serviceType,
		java.util.List<String> serviceSubTypes,
		String address,
		Double latitude,
		Double longitude,
		Integer distanceMeters,
		String phone,
		String primaryPhone,
		String website,
		String source,
		String whatsappNumber,
		String availabilityStatus,
		String availabilityLabel,
		boolean verified,
		boolean claimed,
		boolean showClaimLink
) {
}
