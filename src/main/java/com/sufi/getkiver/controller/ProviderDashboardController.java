package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.partner.ProviderDtos;
import com.sufi.getkiver.security.ProviderPrincipal;
import com.sufi.getkiver.service.FileStorageService;
import com.sufi.getkiver.service.ProviderWorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/provider/me")
@RequiredArgsConstructor
public class ProviderDashboardController {

	private final ProviderWorkflowService providerWorkflowService;
	private final FileStorageService fileStorageService;

	@GetMapping
	public ProviderDtos.ProviderSummary me(Authentication authentication) {
		return providerWorkflowService.myProfile(principal(authentication).userId());
	}

	@GetMapping("/profile")
	public ProviderDtos.ProviderSummary profile(Authentication authentication) {
		return providerWorkflowService.myProfile(principal(authentication).userId());
	}

	@PostMapping("/update-request")
	public ProviderDtos.RequestSummary updateRequest(Authentication authentication, @Valid @RequestBody ProviderDtos.UpdateRequest request) {
		return providerWorkflowService.createUpdateRequest(principal(authentication).userId(), request);
	}

	@PutMapping("/availability")
	public ProviderDtos.SimpleMessage availability(Authentication authentication, @Valid @RequestBody ProviderDtos.AvailabilityRequest request) {
		return providerWorkflowService.updateAvailability(principal(authentication).userId(), request.availabilityStatus());
	}

	@PostMapping("/work-photos")
	public ProviderDtos.SimpleMessage uploadWorkPhoto(Authentication authentication, @RequestParam("file") MultipartFile file) {
		String imageUrl = fileStorageService.storePublicImage(file);
		return providerWorkflowService.addWorkPhoto(principal(authentication).userId(), imageUrl);
	}

	@DeleteMapping("/work-photos/{photoId}")
	public ProviderDtos.SimpleMessage deleteWorkPhoto(Authentication authentication, @PathVariable Long photoId) {
		return providerWorkflowService.deleteWorkPhoto(principal(authentication).userId(), photoId);
	}

	@GetMapping("/requests")
	public List<ProviderDtos.RequestSummary> requests(Authentication authentication) {
		return providerWorkflowService.myRequests(principal(authentication).userId());
	}

	private ProviderPrincipal principal(Authentication authentication) {
		return (ProviderPrincipal) authentication.getPrincipal();
	}
}
