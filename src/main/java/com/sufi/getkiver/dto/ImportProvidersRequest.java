package com.sufi.getkiver.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ImportProvidersRequest(
		@NotBlank(message = "serviceType is required")
		String serviceType,

		@NotBlank(message = "location is required")
		String location,

		@NotNull(message = "radius is required")
		@Min(value = 100, message = "radius must be at least 100 meters")
		@Max(value = 50000, message = "radius must be at most 50000 meters")
		Integer radius
) {
}
