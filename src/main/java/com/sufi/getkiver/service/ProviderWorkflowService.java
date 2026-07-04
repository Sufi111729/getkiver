package com.sufi.getkiver.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sufi.getkiver.dto.partner.ProviderDtos;
import com.sufi.getkiver.entity.AvailabilityStatus;
import com.sufi.getkiver.entity.OtpPurpose;
import com.sufi.getkiver.entity.ProviderClaimRequest;
import com.sufi.getkiver.entity.ProviderPhoto;
import com.sufi.getkiver.entity.ProviderRegistrationRequest;
import com.sufi.getkiver.entity.ProviderRegistrationSession;
import com.sufi.getkiver.entity.ProviderSource;
import com.sufi.getkiver.entity.ProviderUpdateRequest;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.ProviderUserRole;
import com.sufi.getkiver.entity.RequestStatus;
import com.sufi.getkiver.entity.ServiceProvider;
import com.sufi.getkiver.entity.VerificationStatus;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.exception.NotFoundException;
import com.sufi.getkiver.repository.ProviderClaimRequestRepository;
import com.sufi.getkiver.repository.ProviderPhotoRepository;
import com.sufi.getkiver.repository.ProviderRegistrationRequestRepository;
import com.sufi.getkiver.repository.ProviderRegistrationSessionRepository;
import com.sufi.getkiver.repository.ProviderUpdateRequestRepository;
import com.sufi.getkiver.repository.ProviderUserRepository;
import com.sufi.getkiver.repository.ServiceProviderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ProviderWorkflowService {

	private final ServiceProviderRepository serviceProviderRepository;
	private final ProviderUserRepository providerUserRepository;
	private final ProviderRegistrationRequestRepository registrationRequestRepository;
	private final ProviderRegistrationSessionRepository registrationSessionRepository;
	private final ProviderClaimRequestRepository claimRequestRepository;
	private final ProviderUpdateRequestRepository updateRequestRepository;
	private final ProviderPhotoRepository providerPhotoRepository;
	private final OtpService otpService;
	private final ServiceCatalogService serviceCatalogService;
	private final ObjectMapper objectMapper;

	@Transactional
	public ProviderDtos.RequestSummary registerProvider(ProviderDtos.ProviderFormRequest request) {
		String primaryPhone = otpService.normalizePhone(request.primaryPhone());
		otpService.requireVerified(primaryPhone, OtpPurpose.REGISTER_PROVIDER);
		String whatsapp = normalizeNullablePhone(request.whatsappNumber());
		ServiceCatalogService.Selection serviceSelection = serviceCatalogService.validateSelection(
				request.serviceTypeId(),
				request.serviceSubTypeIds(),
				request.customServiceName(),
				request.serviceType(),
				request.serviceSubTypes()
		);
		if (hasDuplicate(request, primaryPhone, whatsapp, null, serviceSelection.serviceType())) {
			throw new BadRequestException("A similar business is already listed. Please claim the existing listing instead.");
		}

		ProviderUser user = providerUserRepository.findByPhone(primaryPhone)
				.orElseGet(() -> providerUserRepository.save(ProviderUser.builder()
						.phone(primaryPhone)
						.name(request.ownerName())
						.email(request.email())
						.phoneVerified(true)
						.role(ProviderUserRole.TECHNICIAN)
						.build()));
		ProviderRegistrationRequest saved = registrationRequestRepository.save(ProviderRegistrationRequest.builder()
				.requestedByUser(user)
				.submittedDataJson(toJson(request))
				.status(RequestStatus.PENDING)
				.build());
		return requestSummary(saved.getId(), "REGISTRATION", saved.getStatus(), saved.getAdminNote(), saved.getCreatedAt(), saved.getReviewedAt());
	}

	@Transactional
	public ProviderDtos.RequestSummary claimProvider(Long providerId, ProviderDtos.ClaimRequest request) {
		ServiceProvider provider = provider(providerId);
		if (provider.isClaimed() && provider.getVerificationStatus() == VerificationStatus.VERIFIED) {
			throw new BadRequestException("This listing is already claimed.");
		}
		if (claimRequestRepository.existsByProviderAndStatus(provider, RequestStatus.PENDING)) {
			throw new BadRequestException("A claim request is already pending for this listing.");
		}
		String primaryPhone = otpService.normalizePhone(request.mobileNumber());
		otpService.requireVerified(primaryPhone, OtpPurpose.CLAIM_LISTING);
		ProviderUser user = providerUserRepository.findByPhone(primaryPhone)
				.orElseGet(() -> providerUserRepository.save(ProviderUser.builder()
						.phone(primaryPhone)
						.name(request.ownerName())
						.phoneVerified(true)
						.role(ProviderUserRole.TECHNICIAN)
						.build()));
		ProviderClaimRequest saved = claimRequestRepository.save(ProviderClaimRequest.builder()
				.provider(provider)
				.requestedByUser(user)
				.submittedDataJson(toJson(request))
				.proofImageUrl(request.proofImageUrl())
				.proofVideoUrl(request.proofVideoUrl())
				.status(RequestStatus.PENDING)
				.build());
		return requestSummary(saved.getId(), "CLAIM", saved.getStatus(), saved.getAdminNote(), saved.getCreatedAt(), saved.getReviewedAt());
	}

	public List<ProviderDtos.ProviderSummary> searchExisting(String query) {
		if (query == null || query.trim().length() < 2) {
			return List.of();
		}
		return serviceProviderRepository.searchExisting(query.trim()).stream()
				.limit(20)
				.map(this::toSummary)
				.toList();
	}

	public ProviderDtos.ProviderSummary getPublicProvider(Long providerId) {
		ServiceProvider provider = provider(providerId);
		if (!provider.isActive() || provider.getVerificationStatus() == VerificationStatus.REJECTED
				|| provider.getVerificationStatus() == VerificationStatus.SUSPENDED) {
			throw new NotFoundException("Provider not found");
		}
		return toSummary(provider);
	}

	public ProviderUser user(Long userId) {
		return providerUserRepository.findById(userId)
				.filter(ProviderUser::isActive)
				.orElseThrow(() -> new NotFoundException("User not found"));
	}

	public ProviderDtos.ProviderSummary myProfile(Long userId) {
		ProviderUser user = user(userId);
		if (user.getProvider() == null) {
			throw new BadRequestException("No approved provider profile is linked yet.");
		}
		return toSummary(user.getProvider());
	}

	@Transactional
	public ProviderDtos.SimpleMessage updateAvailability(Long userId, AvailabilityStatus availabilityStatus) {
		ProviderUser user = user(userId);
		if (user.getProvider() == null) {
			throw new BadRequestException("No approved provider profile is linked yet.");
		}
		user.getProvider().setAvailabilityStatus(availabilityStatus);
		return new ProviderDtos.SimpleMessage("Availability updated.");
	}

	@Transactional
	public ProviderDtos.RequestSummary createUpdateRequest(Long userId, ProviderDtos.UpdateRequest request) {
		ProviderUser user = user(userId);
		if (user.getProvider() == null) {
			throw new BadRequestException("No approved provider profile is linked yet.");
		}
		serviceCatalogService.validateSelection(
				request.serviceTypeId(),
				request.serviceSubTypeIds(),
				request.customServiceName(),
				request.serviceType(),
				request.serviceSubTypes()
		);
		ProviderUpdateRequest saved = updateRequestRepository.save(ProviderUpdateRequest.builder()
				.provider(user.getProvider())
				.requestedByUser(user)
				.changedFieldsJson(toJson(request))
				.status(RequestStatus.PENDING)
				.build());
		return requestSummary(saved.getId(), "UPDATE", saved.getStatus(), saved.getAdminNote(), saved.getCreatedAt(), saved.getReviewedAt());
	}

	@Transactional
	public ProviderDtos.SimpleMessage addWorkPhoto(Long userId, String imageUrl) {
		ProviderUser user = user(userId);
		if (user.getProvider() == null) {
			throw new BadRequestException("No approved provider profile is linked yet.");
		}
		providerPhotoRepository.save(ProviderPhoto.builder()
				.provider(user.getProvider())
				.imageUrl(imageUrl)
				.publicPhoto(true)
				.build());
		return new ProviderDtos.SimpleMessage("Work photo uploaded.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage deleteWorkPhoto(Long userId, Long photoId) {
		ProviderUser user = user(userId);
		ProviderPhoto photo = providerPhotoRepository.findById(photoId)
				.orElseThrow(() -> new NotFoundException("Photo not found"));
		if (user.getProvider() == null || !photo.getProvider().getId().equals(user.getProvider().getId())) {
			throw new BadRequestException("Photo does not belong to your profile.");
		}
		providerPhotoRepository.delete(photo);
		return new ProviderDtos.SimpleMessage("Work photo removed.");
	}

	public List<ProviderDtos.RequestSummary> myRequests(Long userId) {
		ProviderUser user = user(userId);
		List<ProviderDtos.RequestSummary> requests = new ArrayList<>();
		registrationRequestRepository.findByRequestedByUser(user).forEach(request ->
				requests.add(requestSummary(request.getId(), "REGISTRATION", request.getStatus(), request.getAdminNote(), request.getCreatedAt(), request.getReviewedAt())));
		claimRequestRepository.findByRequestedByUser(user).forEach(request ->
				requests.add(requestSummary(request.getId(), "CLAIM", request.getStatus(), request.getAdminNote(), request.getCreatedAt(), request.getReviewedAt())));
		updateRequestRepository.findByRequestedByUser(user).forEach(request ->
				requests.add(requestSummary(request.getId(), "UPDATE", request.getStatus(), request.getAdminNote(), request.getCreatedAt(), request.getReviewedAt())));
		return requests;
	}

	public ServiceProvider provider(Long providerId) {
		return serviceProviderRepository.findById(providerId)
				.orElseThrow(() -> new NotFoundException("Provider not found"));
	}

	public ProviderDtos.ProviderSummary toSummary(ServiceProvider provider) {
		return new ProviderDtos.ProviderSummary(
				provider.getId(),
				provider.getOsmId(),
				provider.getOsmType(),
				provider.getSource(),
				provider.getBusinessName(),
				provider.getOwnerName(),
				provider.getPrimaryPhone(),
				provider.getWhatsappNumber(),
				provider.getEmail(),
				provider.getServiceType(),
				readStringList(provider.getServiceSubTypes()),
				provider.getAddress(),
				provider.getCity(),
				provider.getState(),
				provider.getLatitude(),
				provider.getLongitude(),
				provider.getServiceRadiusKm(),
				provider.getDescription(),
				provider.getExperienceYears(),
				provider.getWorkingHours(),
				provider.getProfileImageUrl(),
				provider.getShopImageUrl(),
				provider.getVerificationStatus(),
				provider.getAvailabilityStatus(),
				provider.isClaimed(),
				provider.isActive()
		);
	}

	public ServiceProvider toProvider(ProviderDtos.ProviderFormRequest request, ProviderSource source, VerificationStatus status) {
		String primaryPhone = otpService.normalizePhone(request.primaryPhone());
		ServiceCatalogService.Selection serviceSelection = serviceCatalogService.validateSelection(
				request.serviceTypeId(),
				request.serviceSubTypeIds(),
				request.customServiceName(),
				request.serviceType(),
				request.serviceSubTypes()
		);
		return ServiceProvider.builder()
				.source(source)
				.businessName(request.businessName())
				.ownerName(request.ownerName())
				.primaryPhone(primaryPhone)
				.whatsappNumber(normalizeNullablePhone(request.whatsappNumber()))
				.email(request.email())
				.serviceType(serviceCatalogService.normalizedServiceTypeName(serviceSelection.serviceType()))
				.serviceSubTypes(toJson(serviceSelection.subTypeNames()))
				.address(request.address())
				.city(request.city())
				.state(request.state())
				.latitude(request.latitude())
				.longitude(request.longitude())
				.serviceRadiusKm(request.serviceRadiusKm())
				.description(request.description())
				.experienceYears(request.experienceYears())
				.workingHours(request.workingHours())
				.profileImageUrl(request.profileImageUrl())
				.shopImageUrl(request.shopImageUrl())
				.website(request.website())
				.verificationStatus(status)
				.availabilityStatus(AvailabilityStatus.AVAILABLE)
				.claimed(true)
				.active(true)
				.build();
	}

	public void saveProviderServices(ServiceProvider provider, ProviderDtos.ProviderFormRequest request) {
		ServiceCatalogService.Selection serviceSelection = serviceCatalogService.validateSelection(
				request.serviceTypeId(),
				request.serviceSubTypeIds(),
				request.customServiceName(),
				request.serviceType(),
				request.serviceSubTypes()
		);
		serviceCatalogService.replaceProviderServices(provider, serviceSelection);
	}

	public void applyClaim(ServiceProvider provider, ProviderDtos.ClaimRequest request) {
		provider.setSource(ProviderSource.CLAIMED_OSM);
		provider.setBusinessName(request.businessName());
		provider.setOwnerName(request.ownerName());
		provider.setPrimaryPhone(otpService.normalizePhone(request.mobileNumber()));
		provider.setWhatsappNumber(normalizeNullablePhone(request.whatsappNumber()));
		provider.setServiceType(normalizeServiceType(request.serviceType()));
		provider.setServiceSubTypes(toJson(request.serviceSubTypes()));
		provider.setAddress(request.address());
		provider.setLatitude(request.latitude());
		provider.setLongitude(request.longitude());
		provider.setWorkingHours(request.workingHours());
		provider.setServiceRadiusKm(request.serviceRadiusKm());
		provider.setDescription(request.description());
		provider.setShopImageUrl(request.shopPhotoUrl());
		provider.setVerificationStatus(VerificationStatus.VERIFIED);
		provider.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
		provider.setClaimed(true);
		provider.setActive(true);
	}

	public void applyUpdate(ServiceProvider provider, ProviderDtos.UpdateRequest request) {
		ServiceCatalogService.Selection serviceSelection = serviceCatalogService.validateSelection(
				request.serviceTypeId(),
				request.serviceSubTypeIds(),
				request.customServiceName(),
				request.serviceType(),
				request.serviceSubTypes()
		);
		provider.setBusinessName(request.businessName());
		provider.setWhatsappNumber(normalizeNullablePhone(request.whatsappNumber()));
		provider.setServiceType(serviceCatalogService.normalizedServiceTypeName(serviceSelection.serviceType()));
		provider.setServiceSubTypes(toJson(serviceSelection.subTypeNames()));
		provider.setAddress(request.address());
		provider.setLatitude(request.latitude());
		provider.setLongitude(request.longitude());
		provider.setServiceRadiusKm(request.serviceRadiusKm());
		provider.setDescription(request.description());
		provider.setWorkingHours(request.workingHours());
		provider.setShopImageUrl(request.shopImageUrl());
	}

	private boolean hasDuplicate(ProviderDtos.ProviderFormRequest request, String primaryPhone, String whatsapp, Long osmId,
			com.sufi.getkiver.entity.ServiceType serviceType) {
		if (serviceProviderRepository.findByPrimaryPhone(primaryPhone).isPresent()) {
			return true;
		}
		if (whatsapp != null && serviceProviderRepository.findByWhatsappNumber(whatsapp).isPresent()) {
			return true;
		}
		if (osmId != null && serviceProviderRepository.findByOsmIdAndOsmType(osmId, "node").isPresent()) {
			return true;
		}
		String normalizedName = normalizeText(request.businessName());
		String normalizedAddress = normalizeText(request.address());
		String normalizedServiceType = serviceCatalogService.normalizedServiceTypeName(serviceType);
		return serviceProviderRepository.findAll().stream().anyMatch(provider -> {
			boolean sameName = normalizeText(provider.getBusinessName()).equals(normalizedName);
			boolean nearby = provider.getLatitude() != null && provider.getLongitude() != null
					&& distanceMeters(provider.getLatitude(), provider.getLongitude(), request.latitude(), request.longitude()) <= 100;
			boolean sameAddress = normalizeText(provider.getAddress()).equals(normalizedAddress)
					&& normalizeServiceType(provider.getServiceType()).equals(normalizedServiceType);
			return sameName && (nearby || sameAddress);
		});
	}

	private int distanceMeters(double lat1, double lon1, double lat2, double lon2) {
		double earthRadius = 6371000;
		double dLat = Math.toRadians(lat2 - lat1);
		double dLon = Math.toRadians(lon2 - lon1);
		double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(dLon / 2) * Math.sin(dLon / 2);
		return (int) Math.round(earthRadius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
	}

	private ProviderDtos.RequestSummary requestSummary(Long id, String type, RequestStatus status, String note,
			java.time.LocalDateTime createdAt, java.time.LocalDateTime reviewedAt) {
		return new ProviderDtos.RequestSummary(id, type, status, note, createdAt, reviewedAt);
	}

	public String toJson(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JsonProcessingException ex) {
			throw new BadRequestException("Invalid request data.");
		}
	}

	public <T> T fromJson(String json, Class<T> type) {
		try {
			return objectMapper.readValue(json, type);
		} catch (JsonProcessingException ex) {
			throw new BadRequestException("Stored request data is invalid.");
		}
	}

	private List<String> readStringList(String json) {
		if (json == null || json.isBlank()) {
			return List.of();
		}
		try {
			return objectMapper.readValue(json, new TypeReference<>() {
			});
		} catch (JsonProcessingException ex) {
			return List.of();
		}
	}

	private String normalizeNullablePhone(String value) {
		return value == null || value.isBlank() ? null : otpService.normalizePhone(value);
	}

	private String normalizeText(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}

	private String normalizeServiceType(String serviceType) {
		return serviceType == null ? "" : serviceType.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}
}
