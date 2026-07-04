package com.sufi.getkiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
		name = "service_providers",
		uniqueConstraints = @UniqueConstraint(name = "uk_service_provider_osm", columnNames = {"osm_id", "osm_type"})
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceProvider {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "osm_id")
	private Long osmId;

	@Column(name = "osm_type", length = 30)
	private String osmType;

	@Enumerated(EnumType.STRING)
	@Column(length = 30)
	private ProviderSource source;

	@Column(name = "name")
	private String businessName;

	private String ownerName;

	@Column(name = "phone")
	private String primaryPhone;

	private String whatsappNumber;

	private String email;

	@Column(nullable = false, length = 100)
	private String serviceType;

	@Column(columnDefinition = "TEXT")
	private String serviceSubTypes;

	private String website;

	@Column(columnDefinition = "TEXT")
	private String address;

	private String city;

	private String state;

	private Double latitude;

	private Double longitude;

	private Integer serviceRadiusKm;

	@Column(columnDefinition = "TEXT")
	private String description;

	private Integer experienceYears;

	private String workingHours;

	private String profileImageUrl;

	private String shopImageUrl;

	@Enumerated(EnumType.STRING)
	@Column(length = 30)
	private VerificationStatus verificationStatus;

	@Enumerated(EnumType.STRING)
	@Column(length = 30)
	private AvailabilityStatus availabilityStatus;

	@Column(nullable = false)
	private boolean claimed;

	@Column(nullable = false)
	private boolean active;

	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
		if (updatedAt == null) {
			updatedAt = createdAt;
		}
		if (source == null) {
			source = ProviderSource.OPENSTREETMAP;
		}
		if (verificationStatus == null) {
			verificationStatus = VerificationStatus.PENDING;
		}
		if (availabilityStatus == null) {
			availabilityStatus = AvailabilityStatus.AVAILABLE;
		}
		active = true;
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public String getName() {
		return businessName;
	}

	public void setName(String name) {
		this.businessName = name;
	}

	public String getPhone() {
		return primaryPhone;
	}

	public void setPhone(String phone) {
		this.primaryPhone = phone;
	}
}
