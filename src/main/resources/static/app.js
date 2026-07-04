const form = document.getElementById("provider-form");
const serviceTypeSelect = document.getElementById("serviceType");
const subTypeSelect = document.getElementById("subType");
const radiusInput = document.getElementById("radius");
const locationButton = document.getElementById("location-button");
const submitButton = document.getElementById("submit-button");
const loading = document.getElementById("loading");
const message = document.getElementById("message");
const retryButton = document.getElementById("retry-button");
const providersContainer = document.getElementById("providers");
const resultSummary = document.getElementById("result-summary");
const locationStatus = document.getElementById("location-status");

let capturedLatitude = null;
let capturedLongitude = null;
let lastSearchParams = null;
let serviceTypes = [];
let serviceSubTypes = [];
let serviceTypesLoaded = false;
let isSearching = false;
let searchError = "";
let providers = [];
const isDevelopment = ["localhost", "127.0.0.1", ""].includes(window.location.hostname);

loadServiceTypes();

serviceTypeSelect.addEventListener("change", async () => {
	clearMessage();
	const selectedServiceTypeId = serviceTypeSelect.value;
	resetSubTypeSelect();
	if (!selectedServiceTypeId) {
		return;
	}
	await loadSubTypes(selectedServiceTypeId);
});

locationButton.addEventListener("click", () => {
	clearMessage();

	if (!navigator.geolocation) {
		showMessage("Geolocation is not supported by this browser.");
		return;
	}

	locationButton.disabled = true;
	locationStatus.textContent = "Requesting location permission...";

	navigator.geolocation.getCurrentPosition(
		(position) => {
			capturedLatitude = position.coords.latitude;
			capturedLongitude = position.coords.longitude;
			locationStatus.textContent = "Location captured successfully";
			locationButton.disabled = false;
		},
		(error) => {
			capturedLatitude = null;
			capturedLongitude = null;
			locationStatus.textContent = "Location not captured.";
			locationButton.disabled = false;
			const denied = error && error.code === error.PERMISSION_DENIED;
			showMessage(denied
				? "Location permission was denied. Please allow location access to search nearby providers."
				: "Current location is unavailable. Please try again.");
		},
		{
			enableHighAccuracy: true,
			timeout: 12000,
			maximumAge: 60000
		}
	);
});

form.addEventListener("submit", async (event) => {
	event.preventDefault();
	if (!serviceTypesLoaded) {
		showMessage("Loading service types. Please wait.");
		return;
	}
	const serviceType = selectedOptionText(serviceTypeSelect);
	if (!serviceTypeSelect.value || !serviceType) {
		showMessage("Select a service type before searching.");
		return;
	}
	if (!hasValidLocation()) {
		showMessage("Capture your current location before searching.");
		return;
	}

	const radius = Number(radiusInput.value);
	if (!Number.isFinite(radius) || !Number.isInteger(radius) || radius < 1 || radius > 100) {
		showMessage("Please enter a radius between 1 and 100 km.");
		return;
	}
	const subType = selectedOptionText(subTypeSelect);

	const searchParams = {
		serviceType,
		subType: subTypeSelect.value ? subType : null,
		latitude: capturedLatitude,
		longitude: capturedLongitude,
		radiusKm: radius
	};

	lastSearchParams = searchParams;
	await searchProvidersList(searchParams);
});

retryButton.addEventListener("click", async () => {
	if (lastSearchParams) {
		await searchProvidersList(lastSearchParams);
	}
});

async function loadServiceTypes() {
	try {
		serviceTypesLoaded = false;
		serviceTypeSelect.innerHTML = '<option value="">Loading service types...</option>';
		const types = await KiverApi.getServiceTypes();
		serviceTypes = Array.isArray(types) ? types : [];
		serviceTypeSelect.innerHTML = '<option value="">Select service type</option>';
		serviceTypes.forEach((type) => {
			const option = document.createElement("option");
			option.value = type.id;
			option.textContent = type.name;
			serviceTypeSelect.appendChild(option);
		});
		serviceTypesLoaded = true;
	} catch (error) {
		serviceTypeSelect.innerHTML = '<option value="">Unable to load service types</option>';
		showMessage(error.message || "Unable to load service types. Please refresh and try again.");
		logDevelopmentError(error);
	}
}

async function loadSubTypes(serviceTypeId) {
	try {
		subTypeSelect.innerHTML = '<option value="">Loading sub-types...</option>';
		subTypeSelect.disabled = true;
		const subTypes = await KiverApi.getServiceSubTypes(serviceTypeId);
		serviceSubTypes = Array.isArray(subTypes) ? subTypes : [];
		renderSubTypes();
	} catch (error) {
		subTypeSelect.innerHTML = '<option value="">Unable to load sub-types</option>';
		showMessage(error.message || "Unable to load sub-types. Please try again.");
		logDevelopmentError(error);
	}
}

function renderSubTypes() {
	if (!serviceSubTypes.length) {
		subTypeSelect.innerHTML = '<option value="">No sub-types available.</option>';
		subTypeSelect.disabled = true;
		return;
	}

	subTypeSelect.disabled = false;
	subTypeSelect.innerHTML = '<option value="">All services under selected type</option>';
	serviceSubTypes.forEach((subType) => {
		const option = document.createElement("option");
		option.value = subType.id;
		option.textContent = subType.name;
		subTypeSelect.appendChild(option);
	});
}

function resetSubTypeSelect() {
	serviceSubTypes = [];
	subTypeSelect.disabled = true;
	subTypeSelect.innerHTML = '<option value="">Select service type first</option>';
}

async function searchProvidersList(searchParams) {
	isSearching = true;
	searchError = "";
	providers = [];
	renderSearchState();
	retryButton.hidden = true;
	resultSummary.textContent = "Searching nearby providers.";

	try {
		const data = await KiverApi.searchProviders(searchParams);
		providers = Array.isArray(data.providers) ? data.providers : [];
		isSearching = false;
		searchError = "";
		renderSearchState();
		const count = data.count ?? providers.length;
		resultSummary.textContent = `${count} provider${count === 1 ? "" : "s"} found near your location.`;
	} catch (error) {
		isSearching = false;
		searchError = error.message || "Unable to search providers. Please try again.";
		providers = [];
		renderSearchState();
		retryButton.hidden = false;
		resultSummary.textContent = "Search failed.";
		logDevelopmentError(error);
	}
}

function renderSearchState() {
	setLoading(isSearching);
	providersContainer.innerHTML = "";

	if (isSearching) {
		clearMessage();
		return;
	}

	if (searchError) {
		showMessage(searchError);
		return;
	}

	renderProviders(providers);
}

function renderProviders(providerList) {
	providersContainer.innerHTML = "";

	if (providerList.length === 0) {
		showMessage("No providers found in this radius. Try increasing the radius or selecting another service.");
		return;
	}

	clearMessage();
	const fragment = document.createDocumentFragment();
	providerList.forEach((provider) => {
		fragment.appendChild(createProviderCard(provider));
	});
	providersContainer.appendChild(fragment);
}

function createProviderCard(provider) {
	const card = document.createElement("article");
	card.className = "provider-card";

	const heading = document.createElement("div");
	heading.className = "card-heading";

	const title = document.createElement("h3");
	title.textContent = valueOrFallback(provider.name || provider.businessName);

	const statusLine = document.createElement("div");
	statusLine.className = "provider-status-line";
	if (provider.verified) {
		const verified = document.createElement("span");
		verified.className = "verified-badge";
		verified.textContent = "Verified Provider";
		statusLine.appendChild(verified);
	}

	const badge = document.createElement("span");
	badge.className = "badge";
	badge.textContent = valueOrFallback(provider.serviceType);

	heading.append(title);
	if (statusLine.children.length > 0) {
		heading.appendChild(statusLine);
	}
	heading.appendChild(badge);

	if (Array.isArray(provider.serviceSubTypes) && provider.serviceSubTypes.length > 0) {
		const chips = document.createElement("div");
		chips.className = "service-chips";
		provider.serviceSubTypes.forEach((subType) => {
			const chip = document.createElement("span");
			chip.textContent = subType;
			chips.appendChild(chip);
		});
		heading.appendChild(chips);
	}

	const details = document.createElement("div");
	details.className = "details";
	const primaryPhone = provider.phone || provider.primaryPhone || null;
	details.append(
		createDetail("Address", provider.address),
		createDetail("Distance", formatDistance(provider.distanceMeters)),
		createPhoneDetail(primaryPhone),
		createWebsiteDetail(provider.website),
		createDetail("Source", provider.source),
		createDetail("Availability", provider.availabilityLabel)
	);

	const actions = document.createElement("div");
	actions.className = "actions";
	if (primaryPhone) {
		const callLink = document.createElement("a");
		callLink.className = "action call-action";
		callLink.href = `tel:${primaryPhone}`;
		callLink.textContent = "Call Now";
		actions.appendChild(callLink);
	}
	if (provider.verified && provider.whatsappNumber) {
		const whatsappLink = document.createElement("a");
		whatsappLink.className = "action whatsapp-action";
		whatsappLink.href = `https://wa.me/${provider.whatsappNumber.replace(/^\+/, "")}`;
		whatsappLink.target = "_blank";
		whatsappLink.rel = "noopener noreferrer";
		whatsappLink.textContent = "WhatsApp";
		actions.appendChild(whatsappLink);
	}

	card.append(heading, details);
	if (actions.children.length > 0) {
		card.appendChild(actions);
	}
	if (provider.showClaimLink) {
		const claimLink = document.createElement("a");
		claimLink.className = "claim-link";
		claimLink.href = `/claim-listing?providerId=${encodeURIComponent(provider.id || "")}`;
		claimLink.textContent = "Is this your business? Claim this listing";
		card.appendChild(claimLink);
	}
	return card;
}

function createDetail(label, value) {
	const wrapper = document.createElement("div");
	wrapper.className = "detail";

	const labelElement = document.createElement("span");
	labelElement.className = "detail-label";
	labelElement.textContent = label;

	const valueElement = document.createElement("span");
	valueElement.className = value ? "detail-value" : "detail-value not-available";
	valueElement.textContent = valueOrFallback(value);

	wrapper.append(labelElement, valueElement);
	return wrapper;
}

function createPhoneDetail(primaryPhone) {
	const wrapper = document.createElement("div");
	wrapper.className = "detail";

	const labelElement = document.createElement("span");
	labelElement.className = "detail-label";
	labelElement.textContent = "Phone";

	if (primaryPhone) {
		const phoneLink = document.createElement("a");
		phoneLink.className = "detail-value phone-link";
		phoneLink.href = `tel:${primaryPhone}`;
		phoneLink.textContent = formatPhone(primaryPhone);
		wrapper.append(labelElement, phoneLink);
		return wrapper;
	}

	const valueElement = document.createElement("span");
	valueElement.className = "detail-value not-available";
	valueElement.textContent = "Not available";
	wrapper.append(labelElement, valueElement);
	return wrapper;
}

function createWebsiteDetail(website) {
	const wrapper = document.createElement("div");
	wrapper.className = "detail";

	const labelElement = document.createElement("span");
	labelElement.className = "detail-label";
	labelElement.textContent = "Website";

	if (website) {
		const link = document.createElement("a");
		link.className = "detail-value";
		link.href = website;
		link.target = "_blank";
		link.rel = "noopener noreferrer";
		link.textContent = website;
		wrapper.append(labelElement, link);
		return wrapper;
	}

	const valueElement = document.createElement("span");
	valueElement.className = "detail-value not-available";
	valueElement.textContent = "Not available";
	wrapper.append(labelElement, valueElement);
	return wrapper;
}

function setLoading(isLoading) {
	loading.hidden = !isLoading;
	submitButton.disabled = isLoading;
	submitButton.textContent = isLoading ? "Finding Providers..." : "Find Providers";
}

function showMessage(text) {
	message.textContent = text;
	message.hidden = false;
}

function clearMessage() {
	message.textContent = "";
	message.hidden = true;
}

function hasValidLocation() {
	return Number.isFinite(capturedLatitude) && Number.isFinite(capturedLongitude);
}

function selectedOptionText(select) {
	const option = select.options[select.selectedIndex];
	return option ? option.textContent.trim() : "";
}

function logDevelopmentError(error) {
	if (isDevelopment && window.console) {
		console.error(error);
	}
}

function valueOrFallback(value) {
	return value === null || value === undefined || value === "" ? "Not available" : String(value);
}

function formatDistance(distanceMeters) {
	if (distanceMeters === null || distanceMeters === undefined) {
		return null;
	}
	if (distanceMeters < 1000) {
		return `${distanceMeters} m`;
	}
	return `${(distanceMeters / 1000).toFixed(1)} km`;
}

function formatPhone(phone) {
	if (/^\+91[6-9]\d{9}$/.test(phone)) {
		return `${phone.slice(0, 3)} ${phone.slice(3, 8)} ${phone.slice(8)}`;
	}
	return phone;
}
