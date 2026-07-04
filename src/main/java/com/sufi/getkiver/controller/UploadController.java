package com.sufi.getkiver.controller;

import com.sufi.getkiver.dto.partner.ProviderDtos;
import com.sufi.getkiver.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadController {

	private final FileStorageService fileStorageService;

	@PostMapping("/public-image")
	public ProviderDtos.SimpleMessage publicImage(@RequestParam("file") MultipartFile file) {
		return new ProviderDtos.SimpleMessage(fileStorageService.storePublicImage(file));
	}

	@PostMapping("/private-proof")
	public ProviderDtos.SimpleMessage privateProof(@RequestParam("file") MultipartFile file) {
		return new ProviderDtos.SimpleMessage(fileStorageService.storePrivateImage(file));
	}
}
