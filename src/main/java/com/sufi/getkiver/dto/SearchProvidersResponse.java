package com.sufi.getkiver.dto;

import java.util.List;

public record SearchProvidersResponse(
		int count,
		List<SearchProviderResponse> providers
) {
}
