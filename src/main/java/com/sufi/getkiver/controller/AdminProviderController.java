package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.partner.ProviderDtos;
import com.sufi.getkiver.dto.partner.MobileVerificationDtos;
import com.sufi.getkiver.security.ProviderPrincipal;
import com.sufi.getkiver.service.AdminProviderService;
import com.sufi.getkiver.service.MobileVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminProviderController {

	private final AdminProviderService adminProviderService;
	private final MobileVerificationService mobileVerificationService;

	@GetMapping("/providers")
	public List<ProviderDtos.ProviderSummary> providers(@RequestParam(required = false) String query) {
		return adminProviderService.providers(query);
	}

	@GetMapping("/provider-registrations")
	public List<ProviderDtos.AdminRequestRow> registrations() {
		return adminProviderService.pendingRegistrations();
	}

	@GetMapping("/provider-claims")
	public List<ProviderDtos.AdminRequestRow> claims() {
		return adminProviderService.pendingClaims();
	}

	@GetMapping("/provider-update-requests")
	public List<ProviderDtos.AdminRequestRow> updateRequests() {
		return adminProviderService.pendingUpdates();
	}

	@GetMapping("/mobile-verifications")
	public List<MobileVerificationDtos.AdminMobileVerificationRow> mobileVerifications() {
		return mobileVerificationService.adminRows();
	}

	@PutMapping("/provider-registrations/{requestId}/approve")
	public ProviderDtos.SimpleMessage approveRegistration(Authentication authentication, @PathVariable Long requestId) {
		return adminProviderService.approveRegistration(requestId, principal(authentication).userId());
	}

	@PutMapping("/provider-registrations/{requestId}/reject")
	public ProviderDtos.SimpleMessage rejectRegistration(Authentication authentication, @PathVariable Long requestId,
			@RequestBody(required = false) ProviderDtos.AdminDecisionRequest request) {
		return adminProviderService.rejectRegistration(requestId, principal(authentication).userId(), note(request));
	}

	@PutMapping("/provider-claims/{claimId}/approve")
	public ProviderDtos.SimpleMessage approveClaim(Authentication authentication, @PathVariable Long claimId) {
		return adminProviderService.approveClaim(claimId, principal(authentication).userId());
	}

	@PutMapping("/provider-claims/{claimId}/reject")
	public ProviderDtos.SimpleMessage rejectClaim(Authentication authentication, @PathVariable Long claimId,
			@RequestBody(required = false) ProviderDtos.AdminDecisionRequest request) {
		return adminProviderService.rejectClaim(claimId, principal(authentication).userId(), note(request));
	}

	@PutMapping("/provider-update-requests/{requestId}/approve")
	public ProviderDtos.SimpleMessage approveUpdate(Authentication authentication, @PathVariable Long requestId) {
		return adminProviderService.approveUpdate(requestId, principal(authentication).userId());
	}

	@PutMapping("/provider-update-requests/{requestId}/reject")
	public ProviderDtos.SimpleMessage rejectUpdate(Authentication authentication, @PathVariable Long requestId,
			@RequestBody(required = false) ProviderDtos.AdminDecisionRequest request) {
		return adminProviderService.rejectUpdate(requestId, principal(authentication).userId(), note(request));
	}

	@PutMapping("/providers/{providerId}/suspend")
	public ProviderDtos.SimpleMessage suspend(Authentication authentication, @PathVariable Long providerId,
			@RequestBody(required = false) ProviderDtos.AdminDecisionRequest request) {
		return adminProviderService.suspendProvider(providerId, principal(authentication).userId(), note(request));
	}

	@PutMapping("/providers/{providerId}/activate")
	public ProviderDtos.SimpleMessage activate(Authentication authentication, @PathVariable Long providerId) {
		return adminProviderService.activateProvider(providerId, principal(authentication).userId());
	}

	@PutMapping("/mobile-verifications/{requestId}/approve")
	public MobileVerificationDtos.VerificationStatusResponse approveMobileVerification(
			Authentication authentication,
			@PathVariable Long requestId) {
		return mobileVerificationService.approve(requestId, principal(authentication).userId());
	}

	@PutMapping("/mobile-verifications/{requestId}/reject")
	public MobileVerificationDtos.VerificationStatusResponse rejectMobileVerification(
			Authentication authentication,
			@PathVariable Long requestId,
			@RequestBody(required = false) MobileVerificationDtos.RejectRequest request) {
		return mobileVerificationService.reject(requestId, principal(authentication).userId(), request == null ? null : request.reason());
	}

	private ProviderPrincipal principal(Authentication authentication) {
		return (ProviderPrincipal) authentication.getPrincipal();
	}

	private String note(ProviderDtos.AdminDecisionRequest request) {
		return request == null ? null : request.note();
	}
}
