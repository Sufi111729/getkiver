package com.sufi.getkiver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveProviderRequest(
		@NotNull Long osmId,
		@NotBlank String osmType,
		String name,
		@NotBlank String serviceType,
		String phone,
		String website,
		String address,
		@NotNull Double latitude,
		@NotNull Double longitude
) {
}
