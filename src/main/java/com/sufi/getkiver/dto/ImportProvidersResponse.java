package com.sufi.getkiver.dto;

import java.util.List;

public record ImportProvidersResponse(
		int saved,
		List<ServiceProviderResponse> providers
) {
}
