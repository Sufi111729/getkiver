package com.sufi.getkiver.dto.partner;

import com.sufi.getkiver.entity.AvailabilityStatus;
import com.sufi.getkiver.entity.ProviderSource;
import com.sufi.getkiver.entity.RequestStatus;
import com.sufi.getkiver.entity.VerificationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class ProviderDtos {

	private ProviderDtos() {
	}

	public record ProviderFormRequest(
			Long providerRegistrationSessionId,
			@NotBlank String primaryPhone,
			@NotBlank @Size(min = 2) String businessName,
			@NotBlank @Size(min = 2) String ownerName,
			String whatsappNumber,
			@NotBlank @Email String email,
			@NotNull Long serviceTypeId,
			@NotEmpty List<Long> serviceSubTypeIds,
			String customServiceName,
			String serviceType,
			List<String> serviceSubTypes,
			@NotBlank String address,
			@NotNull Double latitude,
			@NotNull Double longitude,
			@NotNull @Min(1) @Max(100) Integer serviceRadiusKm,
			@NotBlank String city,
			@NotBlank String state,
			String description,
			@NotNull @Min(0) @Max(60) Integer experienceYears,
			@NotBlank String workingHours,
			String profileImageUrl,
			String shopImageUrl,
			String website,
			String googleBusinessUrl,
			Boolean emergencyServiceAvailable
	) {
	}

	public record ClaimRequest(
			@NotBlank String businessName,
			@NotBlank String ownerName,
			@NotBlank String mobileNumber,
			String whatsappNumber,
			@NotBlank String serviceType,
			@NotEmpty List<String> serviceSubTypes,
			@NotBlank String address,
			@NotNull Double latitude,
			@NotNull Double longitude,
			String workingHours,
			Integer serviceRadiusKm,
			String description,
			String shopPhotoUrl,
			List<String> workPhotoUrls,
			String proofImageUrl,
			String proofVideoUrl
	) {
	}

	public record UpdateRequest(
			@NotBlank String businessName,
			String whatsappNumber,
			@NotNull Long serviceTypeId,
			@NotEmpty List<Long> serviceSubTypeIds,
			String customServiceName,
			String serviceType,
			List<String> serviceSubTypes,
			@NotBlank String address,
			@NotNull Double latitude,
			@NotNull Double longitude,
			Integer serviceRadiusKm,
			String description,
			String workingHours,
			String shopImageUrl
	) {
	}

	public record ProviderSummary(
			Long id,
			Long osmId,
			String osmType,
			ProviderSource source,
			String businessName,
			String ownerName,
			String primaryPhone,
			String whatsappNumber,
			String email,
			String serviceType,
			List<String> serviceSubTypes,
			String address,
			String city,
			String state,
			Double latitude,
			Double longitude,
			Integer serviceRadiusKm,
			String description,
			Integer experienceYears,
			String workingHours,
			String profileImageUrl,
			String shopImageUrl,
			VerificationStatus verificationStatus,
			AvailabilityStatus availabilityStatus,
			boolean claimed,
			boolean active
	) {
	}

	public record RequestSummary(
			Long id,
			String type,
			RequestStatus status,
			String adminNote,
			LocalDateTime createdAt,
			LocalDateTime reviewedAt
	) {
	}

	public record SimpleMessage(String message) {
	}

	public record AvailabilityRequest(@NotNull AvailabilityStatus availabilityStatus) {
	}

	public record AdminDecisionRequest(String note) {
	}

	public record AdminRequestRow(
			Long id,
			Long providerId,
			Long requestedByUserId,
			String submittedDataJson,
			String changedFieldsJson,
			String proofImageUrl,
			String proofVideoUrl,
			RequestStatus status,
			String adminNote,
			LocalDateTime createdAt,
			LocalDateTime reviewedAt
	) {
	}
}
