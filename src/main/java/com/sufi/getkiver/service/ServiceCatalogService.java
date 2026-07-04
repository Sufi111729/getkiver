package com.sufi.getkiver.service;

import com.sufi.getkiver.dto.ServiceCatalogDtos;
import com.sufi.getkiver.entity.ProviderService;
import com.sufi.getkiver.entity.ServiceProvider;
import com.sufi.getkiver.entity.ServiceSubType;
import com.sufi.getkiver.entity.ServiceType;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.exception.NotFoundException;
import com.sufi.getkiver.repository.ProviderServiceRepository;
import com.sufi.getkiver.repository.ServiceSubTypeRepository;
import com.sufi.getkiver.repository.ServiceTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ServiceCatalogService {

	private final ServiceTypeRepository serviceTypeRepository;
	private final ServiceSubTypeRepository serviceSubTypeRepository;
	private final ProviderServiceRepository providerServiceRepository;

	public List<ServiceCatalogDtos.ServiceTypeResponse> activeServiceTypes() {
		return serviceTypeRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
				.map(this::toResponse)
				.toList();
	}

	public List<ServiceCatalogDtos.ServiceSubTypeResponse> activeSubTypes(Long serviceTypeId) {
		requireServiceType(serviceTypeId);
		return serviceSubTypeRepository.findByServiceTypeIdAndActiveTrueOrderByDisplayOrderAscNameAsc(serviceTypeId).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional
	public ServiceCatalogDtos.ServiceTypeResponse createServiceType(ServiceCatalogDtos.ServiceTypeRequest request) {
		ServiceType serviceType = ServiceType.builder()
				.name(request.name().trim())
				.slug(slug(request.name()))
				.icon(blankToNull(request.icon()))
				.displayOrder(request.displayOrder() == null ? 0 : request.displayOrder())
				.active(true)
				.build();
		return toResponse(serviceTypeRepository.save(serviceType));
	}

	@Transactional
	public ServiceCatalogDtos.ServiceTypeResponse updateServiceType(Long id, ServiceCatalogDtos.ServiceTypeRequest request) {
		ServiceType serviceType = requireServiceType(id);
		serviceType.setName(request.name().trim());
		serviceType.setSlug(slug(request.name()));
		serviceType.setIcon(blankToNull(request.icon()));
		serviceType.setDisplayOrder(request.displayOrder() == null ? serviceType.getDisplayOrder() : request.displayOrder());
		return toResponse(serviceType);
	}

	@Transactional
	public ServiceCatalogDtos.ServiceTypeResponse updateServiceTypeStatus(Long id, boolean active) {
		ServiceType serviceType = requireServiceType(id);
		serviceType.setActive(active);
		return toResponse(serviceType);
	}

	@Transactional
	public ServiceCatalogDtos.ServiceSubTypeResponse createSubType(ServiceCatalogDtos.ServiceSubTypeRequest request) {
		ServiceType serviceType = requireServiceType(request.serviceTypeId());
		ServiceSubType subType = ServiceSubType.builder()
				.serviceType(serviceType)
				.name(request.name().trim())
				.slug(slug(request.name()))
				.displayOrder(request.displayOrder() == null ? 0 : request.displayOrder())
				.active(true)
				.build();
		return toResponse(serviceSubTypeRepository.save(subType));
	}

	@Transactional
	public ServiceCatalogDtos.ServiceSubTypeResponse updateSubType(Long id, ServiceCatalogDtos.ServiceSubTypeRequest request) {
		ServiceSubType subType = requireSubType(id);
		ServiceType serviceType = requireServiceType(request.serviceTypeId());
		subType.setServiceType(serviceType);
		subType.setName(request.name().trim());
		subType.setSlug(slug(request.name()));
		subType.setDisplayOrder(request.displayOrder() == null ? subType.getDisplayOrder() : request.displayOrder());
		return toResponse(subType);
	}

	@Transactional
	public ServiceCatalogDtos.ServiceSubTypeResponse updateSubTypeStatus(Long id, boolean active) {
		ServiceSubType subType = requireSubType(id);
		subType.setActive(active);
		return toResponse(subType);
	}

	public Selection validateSelection(Long serviceTypeId, List<Long> serviceSubTypeIds, String customServiceName) {
		return validateSelection(serviceTypeId, serviceSubTypeIds, customServiceName, null, null);
	}

	public Selection validateSelection(Long serviceTypeId, List<Long> serviceSubTypeIds, String customServiceName,
			String legacyServiceType, List<String> legacyServiceSubTypes) {
		if (serviceTypeId == null) {
			return validateLegacySelection(legacyServiceType, legacyServiceSubTypes, customServiceName);
		}
		if (serviceSubTypeIds == null || serviceSubTypeIds.isEmpty()) {
			if (legacyServiceSubTypes != null && !legacyServiceSubTypes.isEmpty()) {
				return validateLegacySelection(legacyServiceType, legacyServiceSubTypes, customServiceName);
			}
			throw new BadRequestException("Please select at least one service sub-type.");
		}
		ServiceType serviceType = requireServiceType(serviceTypeId);
		if (!serviceType.isActive()) {
			throw new BadRequestException("Selected service type is inactive.");
		}

		Set<Long> uniqueIds = new LinkedHashSet<>(serviceSubTypeIds);
		List<ServiceSubType> subTypes = serviceSubTypeRepository.findByIdIn(uniqueIds.stream().toList()).stream()
				.sorted(Comparator.comparing(ServiceSubType::getDisplayOrder).thenComparing(ServiceSubType::getName))
				.toList();
		if (subTypes.size() != uniqueIds.size()) {
			throw new BadRequestException("One or more service sub-types are invalid.");
		}
		for (ServiceSubType subType : subTypes) {
			if (!subType.getServiceType().getId().equals(serviceTypeId)) {
				throw new BadRequestException("Selected service sub-type does not belong to the service type.");
			}
			if (!subType.isActive()) {
				throw new BadRequestException("Selected service sub-type is inactive.");
			}
		}

		boolean otherSelected = subTypes.stream().anyMatch(this::isOther);
		String custom = blankToNull(customServiceName);
		if (otherSelected && custom == null) {
			throw new BadRequestException("Enter custom service when Other is selected.");
		}
		if (!otherSelected && custom != null) {
			throw new BadRequestException("Custom service is allowed only when Other is selected.");
		}
		List<String> names = subTypes.stream()
				.map(subType -> isOther(subType) && custom != null ? custom : subType.getName())
				.toList();
		return new Selection(serviceType, subTypes, names, custom);
	}

	private Selection validateLegacySelection(String legacyServiceType, List<String> legacyServiceSubTypes, String customServiceName) {
		if (legacyServiceType == null || legacyServiceType.isBlank()) {
			throw new BadRequestException("Service type is required.");
		}
		ServiceType serviceType = serviceTypeRepository.findBySlug(slug(legacyServiceType))
				.orElseThrow(() -> new BadRequestException("Service type is required."));
		List<String> requestedSubTypes = legacyServiceSubTypes == null ? List.of() : legacyServiceSubTypes.stream()
				.filter(value -> value != null && !value.isBlank())
				.toList();
		if (requestedSubTypes.isEmpty()) {
			throw new BadRequestException("Please select at least one service sub-type.");
		}
		List<ServiceSubType> availableSubTypes = serviceSubTypeRepository.findByServiceTypeIdOrderByDisplayOrderAscNameAsc(serviceType.getId());
		List<ServiceSubType> matched = availableSubTypes.stream()
				.filter(subType -> requestedSubTypes.stream().anyMatch(value ->
						normalize(value).equals(normalize(subType.getName())) || normalize(value).equals(subType.getSlug())))
				.toList();
		if (matched.isEmpty()) {
			throw new BadRequestException("Please select at least one service sub-type.");
		}
		boolean otherSelected = matched.stream().anyMatch(this::isOther);
		String custom = blankToNull(customServiceName);
		if (otherSelected && custom == null) {
			custom = requestedSubTypes.stream().filter(value -> !normalize(value).equals("other")).findFirst().orElse(null);
			custom = blankToNull(custom);
		}
		if (otherSelected && custom == null) {
			throw new BadRequestException("Enter custom service when Other is selected.");
		}
		if (!otherSelected && custom != null) {
			throw new BadRequestException("Custom service is allowed only when Other is selected.");
		}
		String resolvedCustom = custom;
		List<String> names = matched.stream()
				.map(subType -> isOther(subType) && resolvedCustom != null ? resolvedCustom : subType.getName())
				.toList();
		return new Selection(serviceType, matched, names, resolvedCustom);
	}

	@Transactional
	public void replaceProviderServices(ServiceProvider provider, Selection selection) {
		providerServiceRepository.deleteByProvider(provider);
		for (ServiceSubType subType : selection.subTypes()) {
			providerServiceRepository.save(ProviderService.builder()
					.provider(provider)
					.serviceType(selection.serviceType())
					.serviceSubType(subType)
					.customServiceName(isOther(subType) ? selection.customServiceName() : null)
					.active(true)
					.build());
		}
	}

	public String normalizedServiceTypeName(ServiceType serviceType) {
		return serviceType.getName().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}

	public String serviceTypeName(Long serviceTypeId) {
		return requireServiceType(serviceTypeId).getName();
	}

	public String serviceSubTypeName(Long serviceSubTypeId) {
		return requireSubType(serviceSubTypeId).getName();
	}

	ServiceType requireServiceType(Long id) {
		return serviceTypeRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Service type not found"));
	}

	ServiceSubType requireSubType(Long id) {
		return serviceSubTypeRepository.findById(id)
				.orElseThrow(() -> new NotFoundException("Service sub-type not found"));
	}

	private boolean isOther(ServiceSubType subType) {
		return "other".equals(subType.getSlug());
	}

	private ServiceCatalogDtos.ServiceTypeResponse toResponse(ServiceType serviceType) {
		return new ServiceCatalogDtos.ServiceTypeResponse(
				serviceType.getId(),
				serviceType.getName(),
				serviceType.getSlug(),
				serviceType.getIcon(),
				serviceType.isActive(),
				serviceType.getDisplayOrder()
		);
	}

	private ServiceCatalogDtos.ServiceSubTypeResponse toResponse(ServiceSubType subType) {
		return new ServiceCatalogDtos.ServiceSubTypeResponse(
				subType.getId(),
				subType.getServiceType().getId(),
				subType.getName(),
				subType.getSlug(),
				subType.isActive(),
				subType.getDisplayOrder()
		);
	}

	public static String slug(String value) {
		String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "");
		String slug = normalized.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("^-|-$", "");
		if (slug.isBlank()) {
			throw new BadRequestException("Name is required.");
		}
		return slug;
	}

	private String blankToNull(String value) {
		return value == null || value.trim().isBlank() ? null : value.trim();
	}

	private String normalize(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}

	public record Selection(
			ServiceType serviceType,
			List<ServiceSubType> subTypes,
			List<String> subTypeNames,
			String customServiceName
	) {
	}
}
