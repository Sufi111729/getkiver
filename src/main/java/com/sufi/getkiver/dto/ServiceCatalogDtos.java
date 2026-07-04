package com.sufi.getkiver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class ServiceCatalogDtos {

	private ServiceCatalogDtos() {
	}

	public record ServiceTypeResponse(
			Long id,
			String name,
			String slug,
			String icon,
			boolean isActive,
			Integer displayOrder
	) {
	}

	public record ServiceSubTypeResponse(
			Long id,
			Long serviceTypeId,
			String name,
			String slug,
			boolean isActive,
			Integer displayOrder
	) {
	}

	public record ServiceTypeRequest(
			@NotBlank String name,
			String icon,
			Integer displayOrder
	) {
	}

	public record ServiceSubTypeRequest(
			@NotNull Long serviceTypeId,
			@NotBlank String name,
			Integer displayOrder
	) {
	}

	public record StatusRequest(@NotNull Boolean active) {
	}
}
