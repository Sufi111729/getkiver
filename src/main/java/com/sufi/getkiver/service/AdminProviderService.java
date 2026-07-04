package com.sufi.getkiver.service;

import com.sufi.getkiver.dto.partner.ProviderDtos;
import com.sufi.getkiver.entity.ProviderAuditLog;
import com.sufi.getkiver.entity.ProviderClaimRequest;
import com.sufi.getkiver.entity.ProviderRegistrationRequest;
import com.sufi.getkiver.entity.ProviderSource;
import com.sufi.getkiver.entity.ProviderUpdateRequest;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.RequestStatus;
import com.sufi.getkiver.entity.ServiceProvider;
import com.sufi.getkiver.entity.VerificationStatus;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.exception.NotFoundException;
import com.sufi.getkiver.repository.ProviderAuditLogRepository;
import com.sufi.getkiver.repository.ProviderClaimRequestRepository;
import com.sufi.getkiver.repository.ProviderRegistrationRequestRepository;
import com.sufi.getkiver.repository.ProviderUpdateRequestRepository;
import com.sufi.getkiver.repository.ProviderUserRepository;
import com.sufi.getkiver.repository.ServiceProviderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminProviderService {

	private final ServiceProviderRepository serviceProviderRepository;
	private final ProviderRegistrationRequestRepository registrationRequestRepository;
	private final ProviderClaimRequestRepository claimRequestRepository;
	private final ProviderUpdateRequestRepository updateRequestRepository;
	private final ProviderAuditLogRepository auditLogRepository;
	private final ProviderUserRepository providerUserRepository;
	private final ProviderWorkflowService providerWorkflowService;

	public List<ProviderDtos.ProviderSummary> providers(String query) {
		return serviceProviderRepository.findAll().stream()
				.filter(provider -> query == null || query.isBlank()
						|| contains(provider.getBusinessName(), query)
						|| contains(provider.getPrimaryPhone(), query)
						|| contains(provider.getServiceType(), query)
						|| contains(provider.getVerificationStatus().name(), query)
						|| contains(provider.getSource().name(), query))
				.map(providerWorkflowService::toSummary)
				.toList();
	}

	public List<ProviderDtos.AdminRequestRow> pendingRegistrations() {
		return registrationRequestRepository.findByStatus(RequestStatus.PENDING).stream()
				.map(request -> new ProviderDtos.AdminRequestRow(
						request.getId(),
						null,
						request.getRequestedByUser().getId(),
						request.getSubmittedDataJson(),
						null,
						null,
						null,
						request.getStatus(),
						request.getAdminNote(),
						request.getCreatedAt(),
						request.getReviewedAt()))
				.toList();
	}

	public List<ProviderDtos.AdminRequestRow> pendingClaims() {
		return claimRequestRepository.findByStatus(RequestStatus.PENDING).stream()
				.map(request -> new ProviderDtos.AdminRequestRow(
						request.getId(),
						request.getProvider().getId(),
						request.getRequestedByUser().getId(),
						request.getSubmittedDataJson(),
						null,
						request.getProofImageUrl(),
						request.getProofVideoUrl(),
						request.getStatus(),
						request.getAdminNote(),
						request.getCreatedAt(),
						request.getReviewedAt()))
				.toList();
	}

	public List<ProviderDtos.AdminRequestRow> pendingUpdates() {
		return updateRequestRepository.findByStatus(RequestStatus.PENDING).stream()
				.map(request -> new ProviderDtos.AdminRequestRow(
						request.getId(),
						request.getProvider().getId(),
						request.getRequestedByUser().getId(),
						null,
						request.getChangedFieldsJson(),
						null,
						null,
						request.getStatus(),
						request.getAdminNote(),
						request.getCreatedAt(),
						request.getReviewedAt()))
				.toList();
	}

	@Transactional
	public ProviderDtos.SimpleMessage approveRegistration(Long requestId, Long adminId) {
		ProviderRegistrationRequest request = registrationRequestRepository.findById(requestId)
				.orElseThrow(() -> new NotFoundException("Registration request not found"));
		requirePending(request.getStatus());
		ProviderDtos.ProviderFormRequest data = providerWorkflowService.fromJson(request.getSubmittedDataJson(), ProviderDtos.ProviderFormRequest.class);
		ServiceProvider provider = serviceProviderRepository.save(providerWorkflowService.toProvider(
				data,
				ProviderSource.USER_CREATED,
				VerificationStatus.VERIFIED
		));
		providerWorkflowService.saveProviderServices(provider, data);
		ProviderUser user = request.getRequestedByUser();
		user.setProvider(provider);
		request.setStatus(RequestStatus.APPROVED);
		request.setReviewedAt(LocalDateTime.now());
		request.setReviewedByAdminId(adminId);
		audit(provider, adminId, "APPROVE_REGISTRATION", null, providerWorkflowService.toJson(providerWorkflowService.toSummary(provider)), null);
		return new ProviderDtos.SimpleMessage("Provider registration approved.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage rejectRegistration(Long requestId, Long adminId, String note) {
		ProviderRegistrationRequest request = registrationRequestRepository.findById(requestId)
				.orElseThrow(() -> new NotFoundException("Registration request not found"));
		requirePending(request.getStatus());
		request.setStatus(RequestStatus.REJECTED);
		request.setAdminNote(note);
		request.setReviewedAt(LocalDateTime.now());
		request.setReviewedByAdminId(adminId);
		audit(null, adminId, "REJECT_REGISTRATION", request.getSubmittedDataJson(), null, note);
		return new ProviderDtos.SimpleMessage("Provider registration rejected.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage approveClaim(Long claimId, Long adminId) {
		ProviderClaimRequest request = claimRequestRepository.findById(claimId)
				.orElseThrow(() -> new NotFoundException("Claim request not found"));
		requirePending(request.getStatus());
		ServiceProvider provider = request.getProvider();
		String oldData = providerWorkflowService.toJson(providerWorkflowService.toSummary(provider));
		ProviderDtos.ClaimRequest data = providerWorkflowService.fromJson(request.getSubmittedDataJson(), ProviderDtos.ClaimRequest.class);
		providerWorkflowService.applyClaim(provider, data);
		request.getRequestedByUser().setProvider(provider);
		request.setStatus(RequestStatus.APPROVED);
		request.setReviewedAt(LocalDateTime.now());
		request.setReviewedByAdminId(adminId);
		audit(provider, adminId, "APPROVE_CLAIM", oldData, providerWorkflowService.toJson(providerWorkflowService.toSummary(provider)), null);
		return new ProviderDtos.SimpleMessage("Claim approved.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage rejectClaim(Long claimId, Long adminId, String note) {
		ProviderClaimRequest request = claimRequestRepository.findById(claimId)
				.orElseThrow(() -> new NotFoundException("Claim request not found"));
		requirePending(request.getStatus());
		request.setStatus(RequestStatus.REJECTED);
		request.setAdminNote(note);
		request.setReviewedAt(LocalDateTime.now());
		request.setReviewedByAdminId(adminId);
		audit(request.getProvider(), adminId, "REJECT_CLAIM", request.getSubmittedDataJson(), null, note);
		return new ProviderDtos.SimpleMessage("Claim rejected.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage approveUpdate(Long requestId, Long adminId) {
		ProviderUpdateRequest request = updateRequestRepository.findById(requestId)
				.orElseThrow(() -> new NotFoundException("Update request not found"));
		requirePending(request.getStatus());
		ServiceProvider provider = request.getProvider();
		String oldData = providerWorkflowService.toJson(providerWorkflowService.toSummary(provider));
		ProviderDtos.UpdateRequest data = providerWorkflowService.fromJson(request.getChangedFieldsJson(), ProviderDtos.UpdateRequest.class);
		providerWorkflowService.applyUpdate(provider, data);
		request.setStatus(RequestStatus.APPROVED);
		request.setReviewedAt(LocalDateTime.now());
		request.setReviewedByAdminId(adminId);
		audit(provider, adminId, "APPROVE_UPDATE", oldData, providerWorkflowService.toJson(providerWorkflowService.toSummary(provider)), null);
		return new ProviderDtos.SimpleMessage("Profile update approved.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage rejectUpdate(Long requestId, Long adminId, String note) {
		ProviderUpdateRequest request = updateRequestRepository.findById(requestId)
				.orElseThrow(() -> new NotFoundException("Update request not found"));
		requirePending(request.getStatus());
		request.setStatus(RequestStatus.REJECTED);
		request.setAdminNote(note);
		request.setReviewedAt(LocalDateTime.now());
		request.setReviewedByAdminId(adminId);
		audit(request.getProvider(), adminId, "REJECT_UPDATE", request.getChangedFieldsJson(), null, note);
		return new ProviderDtos.SimpleMessage("Profile update rejected.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage suspendProvider(Long providerId, Long adminId, String note) {
		ServiceProvider provider = providerWorkflowService.provider(providerId);
		String oldData = providerWorkflowService.toJson(providerWorkflowService.toSummary(provider));
		provider.setVerificationStatus(VerificationStatus.SUSPENDED);
		provider.setActive(false);
		audit(provider, adminId, "SUSPEND_PROVIDER", oldData, providerWorkflowService.toJson(providerWorkflowService.toSummary(provider)), note);
		return new ProviderDtos.SimpleMessage("Provider suspended.");
	}

	@Transactional
	public ProviderDtos.SimpleMessage activateProvider(Long providerId, Long adminId) {
		ServiceProvider provider = providerWorkflowService.provider(providerId);
		String oldData = providerWorkflowService.toJson(providerWorkflowService.toSummary(provider));
		provider.setActive(true);
		if (provider.getVerificationStatus() == VerificationStatus.SUSPENDED) {
			provider.setVerificationStatus(VerificationStatus.VERIFIED);
		}
		audit(provider, adminId, "ACTIVATE_PROVIDER", oldData, providerWorkflowService.toJson(providerWorkflowService.toSummary(provider)), null);
		return new ProviderDtos.SimpleMessage("Provider activated.");
	}

	private void requirePending(RequestStatus status) {
		if (status != RequestStatus.PENDING) {
			throw new BadRequestException("Request is already reviewed.");
		}
	}

	private void audit(ServiceProvider provider, Long adminId, String action, String oldData, String newData, String note) {
		auditLogRepository.save(ProviderAuditLog.builder()
				.provider(provider)
				.adminId(adminId)
				.actionType(action)
				.oldDataJson(oldData)
				.newDataJson(newData)
				.note(note)
				.build());
	}

	private boolean contains(String value, String query) {
		return value != null && value.toLowerCase().contains(query.toLowerCase());
	}
}
