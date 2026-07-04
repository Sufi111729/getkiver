package com.sufi.getkiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "mobile_verification_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MobileVerificationRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 30)
	private String phoneNumber;

	@Column(nullable = false, unique = true, length = 20)
	private String verificationCode;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private MobileVerificationStatus status;

	@Column(nullable = false)
	private LocalDateTime expiresAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "provider_registration_session_id", nullable = false)
	private ProviderRegistrationSession providerRegistrationSession;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime verifiedAt;

	private Long verifiedByAdminId;

	@Column(columnDefinition = "TEXT")
	private String rejectionReason;

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
		if (status == null) {
			status = MobileVerificationStatus.PENDING;
		}
	}
}
