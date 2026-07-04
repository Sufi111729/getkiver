package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.partner.ProviderDtos;
import com.sufi.getkiver.service.ProviderWorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/providers")
@RequiredArgsConstructor
public class ProviderPublicController {

	private final ProviderWorkflowService providerWorkflowService;

	@GetMapping("/{providerId}")
	public ProviderDtos.ProviderSummary getProvider(@PathVariable Long providerId) {
		return providerWorkflowService.getPublicProvider(providerId);
	}

	@GetMapping("/search-existing")
	public List<ProviderDtos.ProviderSummary> searchExisting(@RequestParam String query) {
		return providerWorkflowService.searchExisting(query);
	}

	@PostMapping("/register")
	public ProviderDtos.RequestSummary register(@Valid @RequestBody ProviderDtos.ProviderFormRequest request) {
		return providerWorkflowService.registerProvider(request);
	}

	@PostMapping("/{providerId}/claim")
	public ProviderDtos.RequestSummary claim(@PathVariable Long providerId, @Valid @RequestBody ProviderDtos.ClaimRequest request) {
		return providerWorkflowService.claimProvider(providerId, request);
	}
}
