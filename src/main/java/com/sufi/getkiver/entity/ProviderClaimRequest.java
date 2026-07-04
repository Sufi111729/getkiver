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
@Table(name = "provider_claim_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderClaimRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "provider_id", nullable = false)
	private ServiceProvider provider;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "requested_by_user_id", nullable = false)
	private ProviderUser requestedByUser;

	@Column(columnDefinition = "TEXT", nullable = false)
	private String submittedDataJson;

	private String proofImageUrl;

	private String proofVideoUrl;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private RequestStatus status;

	@Column(columnDefinition = "TEXT")
	private String adminNote;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime reviewedAt;

	private Long reviewedByAdminId;

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
		if (status == null) {
			status = RequestStatus.PENDING;
		}
	}
}
