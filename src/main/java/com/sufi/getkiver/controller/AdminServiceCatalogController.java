package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.ServiceCatalogDtos;
import com.sufi.getkiver.service.ServiceCatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminServiceCatalogController {

	private final ServiceCatalogService serviceCatalogService;

	@PostMapping("/service-types")
	public ServiceCatalogDtos.ServiceTypeResponse createServiceType(@Valid @RequestBody ServiceCatalogDtos.ServiceTypeRequest request) {
		return serviceCatalogService.createServiceType(request);
	}

	@PutMapping("/service-types/{serviceTypeId}")
	public ServiceCatalogDtos.ServiceTypeResponse updateServiceType(
			@PathVariable Long serviceTypeId,
			@Valid @RequestBody ServiceCatalogDtos.ServiceTypeRequest request) {
		return serviceCatalogService.updateServiceType(serviceTypeId, request);
	}

	@PatchMapping("/service-types/{serviceTypeId}/status")
	public ServiceCatalogDtos.ServiceTypeResponse serviceTypeStatus(
			@PathVariable Long serviceTypeId,
			@Valid @RequestBody ServiceCatalogDtos.StatusRequest request) {
		return serviceCatalogService.updateServiceTypeStatus(serviceTypeId, request.active());
	}

	@PostMapping("/service-sub-types")
	public ServiceCatalogDtos.ServiceSubTypeResponse createSubType(@Valid @RequestBody ServiceCatalogDtos.ServiceSubTypeRequest request) {
		return serviceCatalogService.createSubType(request);
	}

	@PutMapping("/service-sub-types/{subTypeId}")
	public ServiceCatalogDtos.ServiceSubTypeResponse updateSubType(
			@PathVariable Long subTypeId,
			@Valid @RequestBody ServiceCatalogDtos.ServiceSubTypeRequest request) {
		return serviceCatalogService.updateSubType(subTypeId, request);
	}

	@PatchMapping("/service-sub-types/{subTypeId}/status")
	public ServiceCatalogDtos.ServiceSubTypeResponse subTypeStatus(
			@PathVariable Long subTypeId,
			@Valid @RequestBody ServiceCatalogDtos.StatusRequest request) {
		return serviceCatalogService.updateSubTypeStatus(subTypeId, request.active());
	}
}
