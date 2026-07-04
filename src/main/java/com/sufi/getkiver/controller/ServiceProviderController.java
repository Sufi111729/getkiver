package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.ImportProvidersRequest;
import com.sufi.getkiver.dto.ImportProvidersResponse;
import com.sufi.getkiver.dto.SaveProviderRequest;
import com.sufi.getkiver.dto.SearchProviderResponse;
import com.sufi.getkiver.dto.SearchProvidersResponse;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.service.ServiceProviderImportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/providers")
@RequiredArgsConstructor
@Validated
public class ServiceProviderController {

	private final ServiceProviderImportService serviceProviderImportService;

	@GetMapping("/search")
	public SearchProvidersResponse searchProviders(
			@RequestParam(required = false) Long serviceTypeId,
			@RequestParam(required = false) Long serviceSubTypeId,
			@RequestParam(required = false) String service,
			@RequestParam(required = false) Double latitude,
			@RequestParam(required = false) Double longitude,
			@RequestParam(required = false) Double lat,
			@RequestParam(required = false) Double lon,
			@RequestParam(required = false) Integer radiusKm,
			@RequestParam(required = false) Integer radius) {
		Double resolvedLatitude = latitude != null ? latitude : lat;
		Double resolvedLongitude = longitude != null ? longitude : lon;
		Integer resolvedRadiusKm = radiusKm != null ? radiusKm : radius;
		return serviceProviderImportService.searchProviders(serviceTypeId, serviceSubTypeId, service, resolvedLatitude, resolvedLongitude, resolvedRadiusKm);
	}

	@GetMapping("/nearby")
	public SearchProvidersResponse nearbyProviders(
			@RequestParam double lat,
			@RequestParam double lon,
			@RequestParam @Min(value = 1, message = "Radius must be between 1 and 100 km")
			@Max(value = 100, message = "Radius must be between 1 and 100 km") Integer radiusKm,
			@RequestParam String serviceType,
			@RequestParam(required = false) String subType) {
		if (!Double.isFinite(lat) || !Double.isFinite(lon)) {
			throw new BadRequestException("Latitude and longitude are required");
		}
		return serviceProviderImportService.searchNearbyProviders(lat, lon, radiusKm, serviceType, subType);
	}

	@PostMapping("/import")
	@ResponseStatus(HttpStatus.CREATED)
	public ImportProvidersResponse importProviders(@Valid @RequestBody ImportProvidersRequest request) {
		return serviceProviderImportService.importProviders(request);
	}

	@PostMapping("/save")
	@ResponseStatus(HttpStatus.CREATED)
	public SearchProviderResponse saveProvider(@Valid @RequestBody SaveProviderRequest request) {
		return serviceProviderImportService.saveProvider(request);
	}
}
