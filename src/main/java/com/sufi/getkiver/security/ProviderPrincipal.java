package com.sufi.getkiver.security;

import com.sufi.getkiver.entity.ProviderUserRole;

public record ProviderPrincipal(
		Long userId,
		String phone,
		ProviderUserRole role
) {
}
