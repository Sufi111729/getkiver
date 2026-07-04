package com.sufi.getkiver.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.sufi.getkiver.dto.ImportProvidersRequest;
import com.sufi.getkiver.dto.ImportProvidersResponse;
import com.sufi.getkiver.dto.SaveProviderRequest;
import com.sufi.getkiver.dto.SearchProviderResponse;
import com.sufi.getkiver.dto.SearchProvidersResponse;
import com.sufi.getkiver.entity.ServiceSubType;
import com.sufi.getkiver.entity.ServiceType;
import com.sufi.getkiver.dto.ServiceProviderResponse;
import com.sufi.getkiver.entity.ProviderSource;
import com.sufi.getkiver.entity.ServiceProvider;
import com.sufi.getkiver.entity.VerificationStatus;
import com.sufi.getkiver.exception.BadRequestException;
import com.sufi.getkiver.exception.ExternalApiException;
import com.sufi.getkiver.repository.ServiceProviderRepository;
import com.sufi.getkiver.util.PhoneNumberUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ServiceProviderImportService {

	private static final String NOMINATIM_URL = "https://nominatim.openstreetmap.org/search";
	private static final List<String> OVERPASS_URLS = List.of(
			"https://overpass-api.de/api/interpreter",
			"https://lz4.overpass-api.de/api/interpreter",
			"https://z.overpass-api.de/api/interpreter",
			"https://overpass.kumi.systems/api/interpreter"
	);
	private static final int EARTH_RADIUS_METERS = 6371000;
	private static final Pattern JSON_LIST_SPLITTER = Pattern.compile("\\s*,\\s*");

	private static final Map<String, List<TagFilter>> SERVICE_FILTERS = Map.ofEntries(
			Map.entry("electrician", List.of(new TagFilter("craft", "electrician"), new TagFilter("shop", "electrical"))),
			Map.entry("plumber", List.of(new TagFilter("craft", "plumber"))),
			Map.entry("carpenter", List.of(new TagFilter("craft", "carpenter"))),
			Map.entry("painter", List.of(new TagFilter("craft", "painter"))),
			Map.entry("welder", List.of(new TagFilter("craft", "welder"))),
			Map.entry("welder and fabricator", List.of(new TagFilter("craft", "welder"))),
			Map.entry("mechanic", List.of(new TagFilter("craft", "car_repair"), new TagFilter("shop", "car_repair"), new TagFilter("shop", "motorcycle_repair"))),
			Map.entry("car mechanic", List.of(new TagFilter("craft", "car_repair"), new TagFilter("shop", "car_repair"))),
			Map.entry("bike mechanic", List.of(new TagFilter("shop", "motorcycle_repair"))),
			Map.entry("ac repair", List.of(new TagFilter("craft", "hvac"), new TagFilter("shop", "electronics"))),
			Map.entry("ac repair and service", List.of(new TagFilter("craft", "hvac"), new TagFilter("shop", "electronics"))),
			Map.entry("computer repair", List.of(new TagFilter("shop", "computer"), new TagFilter("craft", "electronics_repair"))),
			Map.entry("computer and laptop repair", List.of(new TagFilter("shop", "computer"), new TagFilter("craft", "electronics_repair"))),
			Map.entry("house cleaning", List.of(new TagFilter("shop", "cleaning"), new TagFilter("amenity", "cleaning"))),
			Map.entry("water tank cleaning", List.of(new TagFilter("shop", "cleaning"), new TagFilter("amenity", "cleaning"))),
			Map.entry("web application developer", List.of(new TagFilter("office", "it"), new TagFilter("office", "company"))),
			Map.entry("web developer and it services", List.of(new TagFilter("office", "it"), new TagFilter("office", "company")))
	);

	private static final Map<String, String> NAME_FILTERS = Map.ofEntries(
			Map.entry("electrician", "electrician|electrical"),
			Map.entry("plumber", "plumber|plumbing"),
			Map.entry("carpenter", "carpenter|carpentry"),
			Map.entry("painter", "painter|painting"),
			Map.entry("welder", "welder|welding"),
			Map.entry("mechanic", "mechanic|garage|repair"),
			Map.entry("car mechanic", "mechanic|garage|car repair|auto repair"),
			Map.entry("bike mechanic", "bike repair|motorcycle repair|mechanic"),
			Map.entry("ac repair", "ac repair|air conditioner|hvac|cooling"),
			Map.entry("house cleaning", "house cleaning|cleaning service|cleaner"),
			Map.entry("water tank cleaning", "water tank cleaning|tank cleaning"),
			Map.entry("web application developer", "web application developer|web developer|website developer|software developer|web design|web development"),
			Map.entry("web developer and it services", "web application developer|web developer|website developer|software developer|web design|web development|it services")
	);

	private final RestTemplate restTemplate;
	private final ServiceProviderRepository serviceProviderRepository;
	private final ServiceCatalogService serviceCatalogService;

	@Value("${osm.nominatim.user-agent:getkiver-nearby-service-provider-finder/1.0}")
	private String nominatimUserAgent;

	@Transactional
	public ImportProvidersResponse importProviders(ImportProvidersRequest request) {
		String serviceType = normalizeServiceType(request.serviceType());
		List<TagFilter> filters = SERVICE_FILTERS.get(serviceType);
		if (filters == null) {
			throw new BadRequestException("Unsupported serviceType: " + request.serviceType());
		}

		Coordinate coordinate = geocode(request.location());
		JsonNode elements = fetchOverpassElements(serviceType, filters, request.radius(), coordinate);
		List<ServiceProvider> candidates = new ArrayList<>();

		for (JsonNode element : elements) {
			toEntity(element, serviceType).ifPresent(candidates::add);
		}

		List<ServiceProviderResponse> savedProviders = autoSaveProviders(candidates).stream()
				.map(this::toResponse)
				.toList();

		return new ImportProvidersResponse(savedProviders.size(), savedProviders);
	}

	@Transactional
	public SearchProvidersResponse searchProviders(Long serviceTypeId, Long serviceSubTypeId, String service, Double latitude, Double longitude, Integer radiusKm) {
		if (latitude == null || longitude == null) {
			throw new BadRequestException("Latitude and longitude are required");
		}
		if (!Double.isFinite(latitude) || !Double.isFinite(longitude)) {
			throw new BadRequestException("Latitude and longitude are required");
		}
		if (radiusKm == null || radiusKm < 1 || radiusKm > 100) {
			throw new BadRequestException("Radius must be between 1 and 100 km");
		}
		if (serviceTypeId == null && (service == null || service.isBlank())) {
			return new SearchProvidersResponse(0, List.of());
		}
		String serviceTypeName = resolveServiceTypeName(serviceTypeId, service);
		String serviceSubTypeName = serviceSubTypeId == null ? null : serviceCatalogService.serviceSubTypeName(serviceSubTypeId);
		return searchProvidersByName(serviceTypeName, serviceSubTypeName, latitude, longitude, radiusKm);
	}

	@Transactional
	public SearchProvidersResponse searchNearbyProviders(double latitude, double longitude, Integer radiusKm, String serviceType, String subType) {
		if (!Double.isFinite(latitude) || !Double.isFinite(longitude)) {
			throw new BadRequestException("Latitude and longitude are required");
		}
		return searchProvidersByName(serviceType, subType, latitude, longitude, radiusKm);
	}

	private SearchProvidersResponse searchProvidersByName(String serviceTypeName, String subTypeName, Double latitude, Double longitude, Integer radiusKm) {
		String serviceTypeKey = normalizeServiceType(serviceTypeName);
		List<TagFilter> filters = SERVICE_FILTERS.get(serviceTypeKey);
		if (filters == null) {
			throw new BadRequestException("Unsupported service: " + serviceTypeName);
		}
		if (latitude == null || longitude == null) {
			throw new BadRequestException("Latitude and longitude are required");
		}
		if (radiusKm == null || radiusKm < 1 || radiusKm > 100) {
			throw new BadRequestException("Radius must be between 1 and 100 km");
		}

		int radiusMeters = radiusKm * 1000;
		Coordinate origin = new Coordinate(latitude, longitude);
		Map<String, ServiceProvider> providers = new LinkedHashMap<>();

		JsonNode elements = fetchOverpassElements(serviceTypeKey, filters, radiusMeters, origin);
		List<ServiceProvider> candidates = new ArrayList<>();
		for (JsonNode element : elements) {
			toEntity(element, serviceTypeKey).ifPresent(candidates::add);
		}
		for (ServiceProvider provider : autoSaveProviders(candidates)) {
			if (matchesSubType(provider, subTypeName)) {
				providers.put(providerKey(provider), provider);
			}
		}

		List<SearchProviderResponse> sortedProviders = providers.values().stream()
				.map(provider -> toSearchResponse(provider, origin))
				.collect(Collectors.toCollection(ArrayList::new));
		sortedProviders.sort((left, right) -> {
			int priority = Integer.compare(providerPriority(left), providerPriority(right));
			return priority != 0 ? priority : Integer.compare(left.distanceMeters(), right.distanceMeters());
		});
		return new SearchProvidersResponse(sortedProviders.size(), sortedProviders);
	}

	@Transactional
	public SearchProviderResponse saveProvider(SaveProviderRequest request) {
		ServiceProvider provider = serviceProviderRepository.findByOsmIdAndOsmType(request.osmId(), request.osmType())
				.orElseGet(() -> serviceProviderRepository.save(ServiceProvider.builder()
						.osmId(request.osmId())
						.osmType(request.osmType())
						.source(ProviderSource.OPENSTREETMAP)
						.businessName(request.name())
						.serviceType(normalizeServiceType(request.serviceType()))
						.primaryPhone(PhoneNumberUtils.pickPrimaryPhone(request.phone()))
						.website(request.website())
						.address(request.address())
						.latitude(request.latitude())
						.longitude(request.longitude())
						.build()));

		return toSearchResponse(provider, new Coordinate(request.latitude(), request.longitude()));
	}

	private String resolveServiceTypeName(Long serviceTypeId, String service) {
		if (serviceTypeId != null) {
			return serviceCatalogService.serviceTypeName(serviceTypeId);
		}
		if (service == null || service.isBlank()) {
			throw new BadRequestException("Service type is required");
		}
		return service;
	}

	private boolean matchesSubType(ServiceProvider provider, String selectedName) {
		if (selectedName == null || selectedName.isBlank()) {
			return true;
		}
		List<String> subTypes = serviceSubTypes(provider.getServiceSubTypes());
		if (subTypes.isEmpty()) {
			return true;
		}
		return subTypes.stream().anyMatch(value -> value.equalsIgnoreCase(selectedName));
	}

	private Coordinate geocode(String location) {
		String url = UriComponentsBuilder.fromHttpUrl(NOMINATIM_URL)
				.queryParam("q", location)
				.queryParam("format", "json")
				.queryParam("limit", 1)
				.build()
				.encode()
				.toUriString();

		HttpHeaders headers = new HttpHeaders();
		headers.set(HttpHeaders.USER_AGENT, nominatimUserAgent);

		try {
			ResponseEntity<JsonNode> response = restTemplate.exchange(
					url,
					HttpMethod.GET,
					new HttpEntity<>(headers),
					JsonNode.class
			);
			JsonNode body = response.getBody();
			if (body == null || !body.isArray() || body.isEmpty()) {
				throw new BadRequestException("Location not found: " + location);
			}

			JsonNode first = body.get(0);
			return new Coordinate(first.path("lat").asDouble(), first.path("lon").asDouble());
		} catch (BadRequestException ex) {
			throw ex;
		} catch (RestClientException ex) {
			throw new ExternalApiException("Failed to geocode location with Nominatim", ex);
		}
	}

	private JsonNode fetchOverpassElements(String serviceType, List<TagFilter> filters, Integer radius, Coordinate coordinate) {
		List<String> queries = List.of(
				buildTagOverpassQuery(filters, radius, coordinate),
				buildNameOverpassQuery(serviceType, radius, coordinate)
		);

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
		headers.setAccept(List.of(MediaType.APPLICATION_JSON));
		headers.set(HttpHeaders.USER_AGENT, nominatimUserAgent);

		RestClientException lastException = null;
		for (String query : queries) {
			MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
			form.add("data", query);

			for (String overpassUrl : OVERPASS_URLS) {
				try {
					ResponseEntity<JsonNode> response = restTemplate.postForEntity(
							overpassUrl,
							new HttpEntity<>(form, headers),
							JsonNode.class
					);
					JsonNode elements = response.getBody() == null ? null : response.getBody().path("elements");
					if (elements == null || !elements.isArray()) {
						throw new ExternalApiException("Overpass returned an invalid response");
					}
					if (!elements.isEmpty() || query.equals(queries.get(queries.size() - 1))) {
						return elements;
					}
					break;
				} catch (ExternalApiException ex) {
					throw ex;
				} catch (HttpStatusCodeException ex) {
					lastException = ex;
					if (!ex.getStatusCode().is5xxServerError() && ex.getStatusCode().value() != 429) {
						throw new ExternalApiException("Overpass rejected the search request", ex);
					}
				} catch (RestClientException ex) {
					lastException = ex;
				}
			}
		}

		throw new ExternalApiException("Overpass is busy or rate-limited. Please retry after a minute.", lastException);
	}

	private String buildTagOverpassQuery(List<TagFilter> filters, Integer radius, Coordinate coordinate) {
		String searches = filters.stream()
				.flatMap(filter -> Stream.of("node", "way", "relation")
						.map(type -> String.format(Locale.US,
								"  %s[\"%s\"=\"%s\"](around:%d,%.7f,%.7f);",
								type,
								filter.key(),
								filter.value(),
								radius,
								coordinate.latitude(),
								coordinate.longitude())))
				.collect(Collectors.joining("\n"));

		return "[out:json][timeout:25];\n(\n" + searches + "\n);\nout center tags;";
	}

	private String buildNameOverpassQuery(String serviceType, Integer radius, Coordinate coordinate) {
		String nameRegex = NAME_FILTERS.get(serviceType);
		if (nameRegex == null) {
			return "[out:json][timeout:25];\n();\nout center tags;";
		}
		String searches = Stream.of("node", "way", "relation")
				.flatMap(type -> Stream.of(
						String.format(Locale.US,
								"  %s[\"name\"~\"%s\",i](around:%d,%.7f,%.7f);",
								type,
								nameRegex,
								radius,
								coordinate.latitude(),
								coordinate.longitude()),
						String.format(Locale.US,
								"  %s[\"office\"=\"company\"][\"name\"~\"%s\",i](around:%d,%.7f,%.7f);",
								type,
								nameRegex,
								radius,
								coordinate.latitude(),
								coordinate.longitude())
				))
				.collect(Collectors.joining("\n"));

		return "[out:json][timeout:25];\n(\n" + searches + "\n);\nout center tags;";
	}

	private List<ServiceProvider> searchNominatimProviders(String serviceType, Integer radius, Coordinate origin) {
		String serviceName = serviceDisplayName(serviceType);
		double latitudeDelta = radius / 111320.0;
		double longitudeDelta = radius / (111320.0 * Math.max(0.1, Math.cos(Math.toRadians(origin.latitude()))));
		String viewBox = String.format(Locale.US,
				"%.7f,%.7f,%.7f,%.7f",
				origin.longitude() - longitudeDelta,
				origin.latitude() + latitudeDelta,
				origin.longitude() + longitudeDelta,
				origin.latitude() - latitudeDelta);
		String url = UriComponentsBuilder.fromHttpUrl(NOMINATIM_URL)
				.queryParam("q", serviceName)
				.queryParam("format", "jsonv2")
				.queryParam("addressdetails", 1)
				.queryParam("extratags", 1)
				.queryParam("limit", 20)
				.queryParam("bounded", 1)
				.queryParam("viewbox", viewBox)
				.build()
				.encode()
				.toUriString();

		HttpHeaders headers = new HttpHeaders();
		headers.set(HttpHeaders.USER_AGENT, nominatimUserAgent);

		try {
			ResponseEntity<JsonNode> response = restTemplate.exchange(
					url,
					HttpMethod.GET,
					new HttpEntity<>(headers),
					JsonNode.class
			);
			JsonNode body = response.getBody();
			if (body == null || !body.isArray()) {
				return List.of();
			}

			List<ServiceProvider> providers = new ArrayList<>();
			for (JsonNode result : body) {
				toNominatimEntity(result, serviceType)
						.filter(provider -> distanceMeters(origin, new Coordinate(provider.getLatitude(), provider.getLongitude())) <= radius)
						.ifPresent(providers::add);
			}
			return providers;
		} catch (RestClientException ex) {
			return List.of();
		}
	}

	private Optional<ServiceProvider> toNominatimEntity(JsonNode result, String serviceType) {
		Long osmId = result.path("osm_id").isNumber() ? result.path("osm_id").asLong() : null;
		String osmType = text(result.path("osm_type"));
		Double latitude = parseDouble(result.path("lat"));
		Double longitude = parseDouble(result.path("lon"));
		if (osmId == null || isBlank(osmType) || latitude == null || longitude == null) {
			return Optional.empty();
		}

		JsonNode extraTags = result.path("extratags");
		String name = firstText(result, "name");
		if (isBlank(name) && extraTags.isObject()) {
			name = firstText(extraTags, "name", "operator", "brand", "description");
		}

		String phone = extraTags.isObject() ? firstText(extraTags, "phone", "contact:phone", "mobile", "contact:mobile") : null;
		String website = extraTags.isObject() ? firstText(extraTags, "website", "contact:website") : null;
		String address = text(result.path("display_name"));

		return Optional.of(ServiceProvider.builder()
				.osmId(osmId)
				.osmType(osmType)
				.source(ProviderSource.OPENSTREETMAP)
				.businessName(isBlank(name) ? serviceDisplayName(serviceType) : name)
				.serviceType(serviceType)
				.primaryPhone(PhoneNumberUtils.pickPrimaryPhone(phone))
				.website(website)
				.address(address)
				.latitude(latitude)
				.longitude(longitude)
				.build());
	}

	private Optional<ServiceProvider> toEntity(JsonNode element, String serviceType) {
		Long osmId = element.path("id").isNumber() ? element.path("id").asLong() : null;
		String osmType = text(element.path("type"));
		JsonNode tags = element.path("tags");

		if (osmId == null || isBlank(osmType) || !tags.isObject()) {
			return Optional.empty();
		}

		Double latitude = coordinateValue(element, "lat");
		Double longitude = coordinateValue(element, "lon");
		String name = firstText(tags, "name", "operator", "brand", "description");
		String phone = firstText(tags, "phone", "contact:phone", "mobile", "contact:mobile");
		String website = firstText(tags, "website", "contact:website");
		String address = buildAddress(tags);

		if (latitude == null || longitude == null) {
			return Optional.empty();
		}

		return Optional.of(ServiceProvider.builder()
				.osmId(osmId)
				.osmType(osmType)
				.source(ProviderSource.OPENSTREETMAP)
				.businessName(isBlank(name) ? serviceDisplayName(serviceType) : name)
				.serviceType(serviceType)
				.primaryPhone(PhoneNumberUtils.pickPrimaryPhone(phone))
				.website(website)
				.address(address)
				.latitude(latitude)
				.longitude(longitude)
				.build());
	}

	private Double coordinateValue(JsonNode element, String field) {
		if (element.path(field).isNumber()) {
			return element.path(field).asDouble();
		}

		JsonNode center = element.path("center");
		if (center.path(field).isNumber()) {
			return center.path(field).asDouble();
		}

		return null;
	}

	private String buildAddress(JsonNode tags) {
		String fullAddress = firstText(tags, "addr:full", "addr:place");
		if (!isBlank(fullAddress)) {
			return fullAddress;
		}
		String address = Stream.of("addr:housenumber", "addr:street", "addr:suburb", "addr:city", "addr:postcode")
				.map(key -> text(tags.path(key)))
				.filter(Objects::nonNull)
				.collect(Collectors.joining(", "));
		return isBlank(address) ? null : address;
	}

	private String firstText(JsonNode tags, String... keys) {
		for (String key : keys) {
			String value = text(tags.path(key));
			if (value != null) {
				return value;
			}
		}
		return null;
	}

	private String text(JsonNode node) {
		if (node == null || node.isMissingNode() || node.isNull()) {
			return null;
		}
		String value = node.asText();
		return isBlank(value) ? null : value.trim();
	}

	private Double parseDouble(JsonNode node) {
		String value = text(node);
		if (value == null) {
			return null;
		}
		try {
			return Double.valueOf(value);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}

	private String normalizeServiceType(String serviceType) {
		if (serviceType == null || serviceType.isBlank()) {
			throw new BadRequestException("Service type is required");
		}
		return serviceType.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}

	public String pickPrimaryPhone(String rawPhone) {
		return PhoneNumberUtils.pickPrimaryPhone(rawPhone);
	}

	private String serviceDisplayName(String serviceType) {
		return Stream.of(serviceType.split(" "))
				.filter(part -> !part.isBlank())
				.map(part -> part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1))
				.collect(Collectors.joining(" "));
	}

	private ServiceProviderResponse toResponse(ServiceProvider provider) {
		return new ServiceProviderResponse(
				provider.getId(),
				provider.getOsmId(),
				provider.getOsmType(),
				provider.getBusinessName(),
				provider.getServiceType(),
				provider.getAddress(),
				provider.getLatitude(),
				provider.getLongitude(),
				PhoneNumberUtils.pickPrimaryPhone(provider.getPrimaryPhone())
		);
	}

	private SearchProviderResponse toSearchResponse(ServiceProvider provider, Coordinate origin) {
		Integer distanceMeters = distanceMeters(origin, new Coordinate(provider.getLatitude(), provider.getLongitude()));
		return new SearchProviderResponse(
				provider.getId(),
				provider.getOsmId(),
				provider.getOsmType(),
				provider.getBusinessName(),
				provider.getBusinessName(),
				provider.getServiceType(),
				serviceSubTypes(provider.getServiceSubTypes()),
				provider.getAddress(),
				provider.getLatitude(),
				provider.getLongitude(),
				distanceMeters,
				PhoneNumberUtils.pickPrimaryPhone(provider.getPrimaryPhone()),
				PhoneNumberUtils.pickPrimaryPhone(provider.getPrimaryPhone()),
				provider.getWebsite(),
				sourceLabel(provider.getSource()),
				provider.getWhatsappNumber(),
				provider.getAvailabilityStatus() == null ? null : provider.getAvailabilityStatus().name(),
				availabilityLabel(provider),
				provider.getVerificationStatus() == VerificationStatus.VERIFIED,
				provider.isClaimed(),
				!provider.isClaimed() && isOpenStreetMapSource(provider.getSource())
		);
	}

	private List<ServiceProvider> autoSaveProviders(List<ServiceProvider> candidates) {
		List<ServiceProvider> savedProviders = new ArrayList<>();
		for (ServiceProvider candidate : candidates) {
			if (!isValidProviderRecord(candidate)) {
				continue;
			}
			candidate.setSource(ProviderSource.OPENSTREETMAP);
			findExistingProvider(candidate)
					.map(existing -> mergeExistingProvider(existing, candidate))
					.or(() -> Optional.of(serviceProviderRepository.save(candidate)))
					.ifPresent(savedProviders::add);
		}
		return savedProviders;
	}

	private Optional<ServiceProvider> findExistingProvider(ServiceProvider provider) {
		if (provider.getOsmType() != null && provider.getOsmId() != null) {
			return serviceProviderRepository.findByOsmIdAndOsmType(provider.getOsmId(), provider.getOsmType());
		}
		if (provider.getLatitude() == null || provider.getLongitude() == null || isBlank(provider.getBusinessName())) {
			return Optional.empty();
		}
		String normalizedName = normalizeBusinessName(provider.getBusinessName());
		return serviceProviderRepository.findByServiceTypeAndLatitudeAndLongitude(
						provider.getServiceType(),
						provider.getLatitude(),
						provider.getLongitude()
				).stream()
				.filter(existing -> normalizeBusinessName(existing.getBusinessName()).equals(normalizedName))
				.findFirst();
	}

	private ServiceProvider mergeExistingProvider(ServiceProvider existing, ServiceProvider candidate) {
		if (existing.isClaimed() || existing.getVerificationStatus() == VerificationStatus.VERIFIED) {
			return existing;
		}
		String existingPrimaryPhone = PhoneNumberUtils.pickPrimaryPhone(existing.getPrimaryPhone());
		if (!Objects.equals(existing.getPrimaryPhone(), existingPrimaryPhone)) {
			existing.setPrimaryPhone(existingPrimaryPhone);
		}
		if (isBlank(existing.getPrimaryPhone()) && !isBlank(candidate.getPrimaryPhone())) {
			existing.setPrimaryPhone(PhoneNumberUtils.pickPrimaryPhone(candidate.getPrimaryPhone()));
		}
		if (isBlank(existing.getAddress()) && !isBlank(candidate.getAddress())) {
			existing.setAddress(candidate.getAddress());
		}
		if (isBlank(existing.getBusinessName()) && !isBlank(candidate.getBusinessName())) {
			existing.setBusinessName(candidate.getBusinessName());
		}
		return existing;
	}

	private boolean isValidProviderRecord(ServiceProvider provider) {
		return provider.getOsmType() != null
				&& provider.getOsmId() != null
				&& provider.getLatitude() != null
				&& provider.getLongitude() != null;
	}

	private boolean isOpenStreetMapSource(ProviderSource source) {
		return source == ProviderSource.OPENSTREETMAP || source == ProviderSource.OSM;
	}

	private String sourceLabel(ProviderSource source) {
		return isOpenStreetMapSource(source) ? "OpenStreetMap" : source == null ? "Not available" : source.name();
	}

	private String providerKey(ServiceProvider provider) {
		if (provider.getId() != null) {
			return "db:" + provider.getId();
		}
		if (provider.getOsmId() != null && provider.getOsmType() != null) {
			return provider.getOsmType() + ":" + provider.getOsmId();
		}
		return normalizeBusinessName(provider.getBusinessName()) + ":"
				+ provider.getServiceType() + ":"
				+ String.format(Locale.US, "%.7f:%.7f", provider.getLatitude(), provider.getLongitude());
	}

	private String normalizeBusinessName(String businessName) {
		return businessName == null ? "" : businessName.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
	}

	private List<String> serviceSubTypes(String serviceSubTypes) {
		if (serviceSubTypes == null || serviceSubTypes.isBlank()) {
			return List.of();
		}
		String value = serviceSubTypes.trim();
		if (value.startsWith("[") && value.endsWith("]")) {
			value = value.substring(1, value.length() - 1).replace("\"", "");
		}
		return JSON_LIST_SPLITTER.splitAsStream(value)
				.map(String::trim)
				.filter(part -> !part.isBlank())
				.toList();
	}

	private String availabilityLabel(ServiceProvider provider) {
		if (provider.getAvailabilityStatus() == null) {
			return null;
		}
		return switch (provider.getAvailabilityStatus()) {
			case AVAILABLE -> "Available Now";
			case BUSY -> "Currently Busy";
			case CLOSED -> "Closed";
			case VACATION -> "Temporarily Unavailable";
		};
	}

	private int providerPriority(SearchProviderResponse provider) {
		if (provider.verified() && provider.claimed()) {
			return 0;
		}
		if (provider.verified()) {
			return 1;
		}
		return 2;
	}

	private Integer distanceMeters(Coordinate origin, Coordinate target) {
		double latDistance = Math.toRadians(target.latitude() - origin.latitude());
		double lonDistance = Math.toRadians(target.longitude() - origin.longitude());
		double originLat = Math.toRadians(origin.latitude());
		double targetLat = Math.toRadians(target.latitude());
		double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
				+ Math.cos(originLat) * Math.cos(targetLat)
				* Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		return (int) Math.round(EARTH_RADIUS_METERS * c);
	}

	private record TagFilter(String key, String value) {
	}

	private record Coordinate(Double latitude, Double longitude) {
	}
}
