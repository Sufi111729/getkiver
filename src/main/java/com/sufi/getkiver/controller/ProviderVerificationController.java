package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.partner.MobileVerificationDtos;
import com.sufi.getkiver.service.MobileVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/provider-verification")
@RequiredArgsConstructor
public class ProviderVerificationController {

	private final MobileVerificationService mobileVerificationService;

	@PostMapping("/create-whatsapp-request")
	public MobileVerificationDtos.WhatsAppVerificationResponse createWhatsAppRequest(
			@Valid @RequestBody MobileVerificationDtos.CreateWhatsAppRequest request) {
		return mobileVerificationService.createRequest(request);
	}

	@PostMapping("/mark-message-sent")
	public MobileVerificationDtos.VerificationStatusResponse markMessageSent(
			@Valid @RequestBody MobileVerificationDtos.MarkMessageSentRequest request) {
		return mobileVerificationService.markMessageSent(request.requestId());
	}

	@GetMapping("/status/{requestId}")
	public MobileVerificationDtos.VerificationStatusResponse status(@PathVariable Long requestId) {
		return mobileVerificationService.status(requestId);
	}
}
