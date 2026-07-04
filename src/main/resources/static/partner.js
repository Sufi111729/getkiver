const startNew = document.getElementById("start-new");
const flow = document.getElementById("registration-flow");
const otpForm = document.getElementById("otp-form");
const businessForm = document.getElementById("business-form");
const pendingStatus = document.getElementById("pending-status");
const msg = document.getElementById("partner-message");
const mobileNumber = document.getElementById("mobileNumber");
const mobileCountryCode = document.getElementById("mobileCountryCode");
const otp = document.getElementById("otp");
const otpRow = document.getElementById("otp-row");
const sendOtpButton = document.getElementById("send-otp-button");
const verifyOtpButton = document.getElementById("verify-otp-button");
const selectedLocation = document.getElementById("selected-location");
const serviceTypeSearch = document.getElementById("service-type-search");
const serviceTypeInput = document.getElementById("serviceTypeId");
const serviceTypeOptions = document.getElementById("service-type-options");
const selectedServiceType = document.getElementById("selected-service-type");
const subTypeSection = document.getElementById("service-subtype-section");
const subTypeSearch = document.getElementById("subtype-search");
const subTypeOptions = document.getElementById("subtype-options");
const selectedSubTypeCount = document.getElementById("selected-subtype-count");
const selectedSubTypeTags = document.getElementById("selected-subtype-tags");
const customServiceRow = document.getElementById("custom-service-row");

let verifiedPhone = null;
let businessLocation = null;
let serviceTypes = [];
let serviceSubTypes = [];
let selectedSubTypeIds = new Set();

loadServiceTypes();

startNew.addEventListener("click", () => {
	flow.hidden = false;
	flow.scrollIntoView({ behavior: "smooth" });
});

serviceTypeSearch.addEventListener("input", () => renderServiceTypes(serviceTypeSearch.value));

subTypeSearch.addEventListener("input", () => renderSubTypes(subTypeSearch.value));

sendOtpButton.addEventListener("click", async () => {
	clearErrors();
	const phone = buildIndianPhone(mobileNumber.value);
	if (!phone) {
		setError("mobileNumber", "Enter a valid 10 digit Indian mobile number starting with 6, 7, 8, or 9.");
		return;
	}
	try {
		await api("/api/provider-auth/send-otp", "POST", { phone, purpose: "REGISTER_PROVIDER" });
		otpRow.hidden = false;
		verifyOtpButton.hidden = false;
		show("OTP sent. Check backend console in development mode.");
	} catch (error) {
		show(error.message);
	}
});

verifyOtpButton.addEventListener("click", async () => {
	clearErrors();
	if (!otp.value.trim()) {
		setError("otp", "OTP is required.");
		return;
	}
	try {
		const phone = buildIndianPhone(mobileNumber.value);
		await api("/api/provider-auth/verify-otp", "POST", { phone, otp: otp.value, purpose: "REGISTER_PROVIDER" });
		verifiedPhone = phone;
		mobileNumber.readOnly = true;
		mobileCountryCode.disabled = true;
		businessForm.primaryPhone.value = verifiedPhone;
		otpForm.hidden = true;
		businessForm.hidden = false;
		show("Mobile verified. Fill business details.");
	} catch (error) {
		show(error.message);
	}
});

document.getElementById("use-current-location").addEventListener("click", () => {
	clearErrors();
	if (!navigator.geolocation) {
		setError("location", "Location is not supported by this browser.");
		return;
	}
	selectedLocation.textContent = "Getting current location...";
	navigator.geolocation.getCurrentPosition(async (position) => {
		await setLocation(position.coords.latitude, position.coords.longitude);
	}, () => setError("location", "Please allow location permission."));
});

document.getElementById("search-address").addEventListener("click", async () => {
	clearErrors();
	const query = businessForm.address.value.trim();
	if (!query) {
		setError("address", "Enter address first, then search.");
		return;
	}
	try {
		const response = await fetch(`https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=1&q=${encodeURIComponent(query)}`);
		const results = await response.json();
		if (!Array.isArray(results) || results.length === 0) {
			setError("location", "No location found for this address.");
			return;
		}
		await setLocation(Number(results[0].lat), Number(results[0].lon), results[0]);
	} catch (error) {
		setError("location", "Unable to search address right now.");
	}
});

document.getElementById("choose-on-map").addEventListener("click", async () => {
	clearErrors();
	const value = window.prompt("Paste selected location as: latitude, longitude");
	if (!value) {
		return;
	}
	const [latText, lonText] = value.split(",").map((part) => part.trim());
	const latitude = Number(latText);
	const longitude = Number(lonText);
	if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) {
		setError("location", "Enter valid coordinates like 28.5245, 77.2066.");
		return;
	}
	await setLocation(latitude, longitude);
});

businessForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	clearErrors();
	const data = buildPayload();
	if (!validateBusinessForm(data)) {
		return;
	}
	try {
		await api("/api/providers/register", "POST", data);
		businessForm.hidden = true;
		pendingStatus.hidden = false;
		show("Your business details have been submitted for verification. You will be notified after review.");
	} catch (error) {
		show(error.message);
	}
});

async function loadServiceTypes() {
	try {
		serviceTypes = await KiverApi.getServiceTypes();
		renderServiceTypes();
	} catch (error) {
		show(error.message);
	}
}

async function loadSubTypes(serviceTypeId) {
	try {
		serviceSubTypes = await KiverApi.getServiceSubTypes(serviceTypeId);
		renderSubTypes();
	} catch (error) {
		show(error.message);
	}
}

function renderServiceTypes(filter = "") {
	serviceTypeOptions.innerHTML = "";
	const query = filter.trim().toLowerCase();
	const matches = serviceTypes
		.filter((type) => !query || type.name.toLowerCase().includes(query))
		.slice(0, 80);
	if (matches.length === 0) {
		const empty = document.createElement("div");
		empty.className = "service-type-empty";
		empty.textContent = "No service type found";
		serviceTypeOptions.appendChild(empty);
		return;
	}
	matches.forEach((type) => {
		const option = document.createElement("button");
		option.type = "button";
		option.className = "service-type-option";
		option.dataset.id = type.id;
		option.innerHTML = `<span class="catalog-icon">${escapeHtml(iconText(type.icon))}</span><span>${escapeHtml(type.name)}</span>`;
		option.addEventListener("click", async () => {
			await selectServiceType(type);
		});
		serviceTypeOptions.appendChild(option);
	});
}

async function selectServiceType(type) {
	clearErrors();
	serviceTypeInput.value = type.id;
	selectedServiceType.textContent = type.name;
	selectedSubTypeIds = new Set();
	businessForm.customServiceName.value = "";
	customServiceRow.hidden = true;
	subTypeSearch.value = "";
	subTypeSection.hidden = false;
	await loadSubTypes(type.id);
}

function renderSubTypes(filter = "") {
	subTypeOptions.innerHTML = "";
	const query = filter.trim().toLowerCase();
	serviceSubTypes
		.filter((subType) => !query || subType.name.toLowerCase().includes(query))
		.forEach((subType) => {
			const id = String(subType.id);
			const label = document.createElement("label");
			label.className = "subtype-option";
			const checkbox = document.createElement("input");
			checkbox.type = "checkbox";
			checkbox.value = id;
			checkbox.checked = selectedSubTypeIds.has(id);
			checkbox.addEventListener("change", () => {
				if (checkbox.checked) {
					selectedSubTypeIds.add(id);
				} else {
					selectedSubTypeIds.delete(id);
				}
				updateSubTypeState();
			});
			const text = document.createElement("span");
			text.textContent = subType.name;
			label.append(checkbox, text);
			subTypeOptions.appendChild(label);
		});
	updateSubTypeState();
}

function updateSubTypeState() {
	const count = selectedSubTypeIds.size;
	selectedSubTypeCount.textContent = `${count} ${count === 1 ? "service" : "services"} selected`;
	selectedSubTypeTags.innerHTML = "";
	selectedSubTypeTags.hidden = count === 0;
	serviceSubTypes
		.filter((subType) => selectedSubTypeIds.has(String(subType.id)))
		.forEach((subType) => {
			const tag = document.createElement("button");
			tag.type = "button";
			tag.className = "selected-tag";
			tag.textContent = `${subType.name} x`;
			tag.addEventListener("click", () => {
				selectedSubTypeIds.delete(String(subType.id));
				renderSubTypes(subTypeSearch.value);
			});
			selectedSubTypeTags.appendChild(tag);
		});
	const otherSelected = serviceSubTypes.some((subType) => selectedSubTypeIds.has(String(subType.id)) && subType.slug === "other");
	customServiceRow.hidden = !otherSelected;
	if (!otherSelected) {
		businessForm.customServiceName.value = "";
	}
}

async function setLocation(latitude, longitude, knownResult = null) {
	businessLocation = { latitude, longitude };
	selectedLocation.textContent = `${latitude.toFixed(6)}, ${longitude.toFixed(6)}`;
	const details = knownResult || await reverseGeocode(latitude, longitude);
	fillAddress(details);
}

async function reverseGeocode(latitude, longitude) {
	try {
		const response = await fetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&lat=${encodeURIComponent(latitude)}&lon=${encodeURIComponent(longitude)}`);
		return await response.json();
	} catch (error) {
		return null;
	}
}

function fillAddress(result) {
	if (!result) {
		return;
	}
	const address = result.address || {};
	if (!businessForm.address.value && result.display_name) {
		businessForm.address.value = result.display_name;
	}
	if (!businessForm.city.value) {
		businessForm.city.value = address.city || address.town || address.village || address.suburb || "";
	}
	if (!businessForm.state.value) {
		businessForm.state.value = address.state || "";
	}
}

function buildPayload() {
	const formData = Object.fromEntries(new FormData(businessForm).entries());
	return {
		primaryPhone: verifiedPhone,
		businessName: formData.businessName?.trim(),
		ownerName: formData.ownerName?.trim(),
		serviceTypeId: numberOrNull(serviceTypeInput.value),
		serviceSubTypeIds: [...selectedSubTypeIds].map(Number),
		customServiceName: formData.customServiceName?.trim() || null,
		address: formData.address?.trim(),
		city: formData.city?.trim(),
		state: formData.state?.trim(),
		latitude: businessLocation?.latitude,
		longitude: businessLocation?.longitude,
		serviceRadiusKm: Number(formData.serviceRadiusKm),
		whatsappNumber: buildOptionalPhone(formData.whatsappNumber, formData.whatsappCountryCode),
		email: formData.email?.trim(),
		experienceYears: Number(formData.experienceYears),
		workingHours: formData.workingHours?.trim(),
		description: formData.description?.trim() || null
	};
}

function validateBusinessForm(data) {
	let valid = true;
	if (!data.primaryPhone) valid = setError("primaryPhone", "Verified mobile number is required.");
	if (!data.businessName || data.businessName.length < 2) valid = setError("businessName", "Business name must be at least 2 characters.");
	if (!data.ownerName || data.ownerName.length < 2) valid = setError("ownerName", "Owner name must be at least 2 characters.");
	if (!data.serviceTypeId) valid = setError("serviceTypeId", "Select your service type.");
	if (!data.serviceSubTypeIds.length) valid = setError("serviceSubTypeIds", "Please select at least one service sub-type.");
	if (hasOtherSelected() && !data.customServiceName) valid = setError("customServiceName", "Enter custom service.");
	if (!businessLocation) valid = setError("location", "Select business location.");
	if (!data.address) valid = setError("address", "Business address is required.");
	if (!data.city) valid = setError("city", "City is required.");
	if (!data.state) valid = setError("state", "State is required.");
	if (!Number.isFinite(data.serviceRadiusKm) || data.serviceRadiusKm < 1 || data.serviceRadiusKm > 100) valid = setError("serviceRadiusKm", "Service radius must be between 1 and 100 km.");
	if (businessForm.whatsappNumber.value.trim() && !data.whatsappNumber) valid = setError("whatsappNumber", "Enter a valid WhatsApp number.");
	if (!data.email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(data.email)) valid = setError("email", "Enter a valid email.");
	if (!Number.isFinite(data.experienceYears) || data.experienceYears < 0 || data.experienceYears > 60) valid = setError("experienceYears", "Experience must be between 0 and 60 years.");
	if (!data.workingHours) valid = setError("workingHours", "Working hours are required.");
	return valid;
}

function hasOtherSelected() {
	return serviceSubTypes.some((subType) => selectedSubTypeIds.has(String(subType.id)) && subType.slug === "other");
}

function numberOrNull(value) {
	const number = Number(value);
	return Number.isFinite(number) && number > 0 ? number : null;
}

function buildOptionalPhone(value, countryCode = "+91") {
	return value && value.trim() ? buildPhone(value, countryCode) : null;
}

function buildIndianPhone(value) {
	return buildPhone(value, "+91");
}

function buildPhone(value, countryCode = "+91") {
	const raw = String(value || "").trim();
	const digits = raw.replace(/\D/g, "");
	const codeDigits = String(countryCode || "+91").replace(/\D/g, "");
	if (countryCode === "+91") {
		const localDigits = digits.replace(/^91(?=[6-9]\d{9}$)/, "").replace(/^0+/, "");
		if (!/^[6-9]\d{9}$/.test(localDigits)) {
			return null;
		}
		return `+91${localDigits}`;
	}
	const normalizedDigits = digits.startsWith(codeDigits) ? digits : `${codeDigits}${digits}`;
	return normalizedDigits.length >= 8 && normalizedDigits.length <= 15 ? `+${normalizedDigits}` : null;
}

function iconText(icon) {
	const icons = {
		bolt: "EL",
		droplet: "PL",
		snowflake: "AC",
		box: "RF",
		"rotate-cw": "WM",
		filter: "RO",
		thermometer: "GY",
		flame: "OV",
		tv: "TV",
		laptop: "IT",
		smartphone: "MB",
		camera: "CC",
		hammer: "CP",
		paintbrush: "PT",
		"brick-wall": "MW",
		grid: "TL",
		wrench: "WF",
		shield: "PC",
		sparkles: "HC",
		plug: "AP",
		"flame-kindling": "GS",
		sun: "SO",
		"battery-charging": "PW",
		wifi: "NW",
		code: "WD",
		car: "DR",
		truck: "MP",
		"book-open": "TU",
		scissors: "BS",
		circle: "OT"
	};
	return icons[icon] || "SV";
}

function escapeHtml(value) {
	return String(value || "")
		.replace(/&/g, "&amp;")
		.replace(/</g, "&lt;")
		.replace(/>/g, "&gt;")
		.replace(/"/g, "&quot;")
		.replace(/'/g, "&#039;");
}

async function api(url, method, body = null) {
	return KiverApi.apiRequest(url, { method, body });
}

function setError(field, text) {
	const target = document.querySelector(`[data-error-for="${field}"]`);
	if (target) {
		target.textContent = text;
	}
	return false;
}

function clearErrors() {
	document.querySelectorAll(".field-error").forEach((error) => {
		error.textContent = "";
	});
}

function show(text) {
	msg.textContent = text;
	msg.hidden = false;
}
