package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.ServiceCatalogDtos;
import com.sufi.getkiver.service.ServiceCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/service-types")
@RequiredArgsConstructor
public class ServiceCatalogController {

	private final ServiceCatalogService serviceCatalogService;

	@GetMapping
	public ResponseEntity<List<ServiceCatalogDtos.ServiceTypeResponse>> serviceTypes() {
		return ResponseEntity.ok(serviceCatalogService.activeServiceTypes());
	}

	@GetMapping("/{serviceTypeId}/sub-types")
	public ResponseEntity<List<ServiceCatalogDtos.ServiceSubTypeResponse>> subTypes(@PathVariable Long serviceTypeId) {
		return ResponseEntity.ok(serviceCatalogService.activeSubTypes(serviceTypeId));
	}
}
