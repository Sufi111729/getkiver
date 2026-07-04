const token = localStorage.getItem("providerToken");
const profileCard = document.getElementById("profile-card");
const updateForm = document.getElementById("update-form");
const availabilityForm = document.getElementById("availability-form");
const photoForm = document.getElementById("photo-form");
const message = document.getElementById("dashboard-message");
const serviceTypeSelect = document.getElementById("dashboard-service-type");
const serviceTypeInput = document.getElementById("dashboard-serviceTypeId");
const serviceSubTypeSection = document.getElementById("dashboard-subtype-section");
const serviceSubTypeOptions = document.getElementById("dashboard-subtype-options");

if (!token) location.href = "/provider-login";

let dashboardServiceTypes = [];
let dashboardSubTypes = [];
let dashboardSelectedSubTypeIds = new Set();
let currentProfile = null;

document.getElementById("logout").addEventListener("click", () => {
	localStorage.removeItem("providerToken");
	location.href = "/provider-login";
});

loadDashboard();
loadServiceTypes();

serviceTypeSelect.addEventListener("change", async () => {
	serviceTypeInput.value = serviceTypeSelect.value;
	dashboardSelectedSubTypeIds = new Set();
	serviceSubTypeSection.hidden = true;
	serviceSubTypeOptions.innerHTML = "";
	if (!serviceTypeSelect.value) {
		return;
	}
	await loadSubTypes(serviceTypeSelect.value);
});

availabilityForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	await api("/api/provider/me/availability", "PUT", { availabilityStatus: document.getElementById("availability").value });
	show("Availability updated.");
	loadDashboard();
});

updateForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	const data = Object.fromEntries(new FormData(updateForm).entries());
	data.latitude = Number(data.latitude);
	data.longitude = Number(data.longitude);
	data.serviceRadiusKm = data.serviceRadiusKm ? Number(data.serviceRadiusKm) : null;
	data.serviceTypeId = Number(serviceTypeInput.value);
	data.serviceSubTypeIds = [...dashboardSelectedSubTypeIds].map(Number);
	data.customServiceName = null;
	await api("/api/provider/me/update-request", "POST", data);
	show("Profile update request submitted for admin approval.");
	loadRequests();
});

photoForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	const file = document.getElementById("work-photo").files[0];
	const data = new FormData();
	data.append("file", file);
	const response = await fetch("/api/provider/me/work-photos", {
		method: "POST",
		headers: { "Authorization": `Bearer ${token}` },
		body: data
	});
	const result = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error((result.messages || ["Upload failed"]).join(" "));
	show("Work photo uploaded.");
	photoForm.reset();
});

async function loadServiceTypes() {
	try {
		dashboardServiceTypes = await KiverApi.getServiceTypes();
		serviceTypeSelect.innerHTML = '<option value="">Select service type</option>';
		dashboardServiceTypes.forEach((type) => {
			const option = document.createElement("option");
			option.value = type.id;
			option.textContent = type.name;
			serviceTypeSelect.appendChild(option);
		});
		applyProfileSelection();
	} catch (error) {
		serviceTypeSelect.innerHTML = '<option value="">Unable to load service types</option>';
		show("Unable to load service types.");
		if (window.console) console.error(error);
	}
}

async function loadSubTypes(serviceTypeId) {
	try {
		dashboardSubTypes = await KiverApi.getServiceSubTypes(serviceTypeId);
		renderSubTypes();
	} catch (error) {
		serviceSubTypeSection.hidden = true;
		serviceSubTypeOptions.innerHTML = "";
		show("Unable to load service sub-types.");
		if (window.console) console.error(error);
	}
}

function renderSubTypes() {
	if (!dashboardSubTypes.length) {
		serviceSubTypeSection.hidden = false;
		serviceSubTypeOptions.innerHTML = '<div class="service-type-empty">No sub-types available.</div>';
		return;
	}

	serviceSubTypeSection.hidden = false;
	serviceSubTypeOptions.innerHTML = "";
	dashboardSubTypes.forEach((subType) => {
		const label = document.createElement("label");
		label.className = "subtype-option";
		const checkbox = document.createElement("input");
		checkbox.type = "checkbox";
		checkbox.value = subType.id;
		checkbox.addEventListener("change", () => {
			if (checkbox.checked) {
				dashboardSelectedSubTypeIds.add(String(subType.id));
			} else {
				dashboardSelectedSubTypeIds.delete(String(subType.id));
			}
		});
		const text = document.createElement("span");
		text.textContent = subType.name;
		label.append(checkbox, text);
		serviceSubTypeOptions.appendChild(label);
	});
}

async function loadDashboard() {
	try {
		currentProfile = await api("/api/provider/me/profile");
		profileCard.innerHTML = `<h3>${escapeHtml(currentProfile.businessName)}</h3><p>${escapeHtml(currentProfile.verificationStatus)}</p><p>${escapeHtml(currentProfile.availabilityStatus)}</p><p>${escapeHtml(currentProfile.primaryPhone || "Phone not available")}</p>`;
		document.getElementById("availability").value = currentProfile.availabilityStatus || "AVAILABLE";
		for (const [key, value] of Object.entries(currentProfile)) {
			if (updateForm[key] && value !== null && value !== undefined) updateForm[key].value = Array.isArray(value) ? value.join(", ") : value;
		}
		applyProfileSelection();
	} catch (error) {
		profileCard.innerHTML = `<p>${escapeHtml(error.message)} Check claim or registration status below.</p>`;
	}
	loadRequests();
}

function applyProfileSelection() {
	if (!currentProfile || dashboardServiceTypes.length === 0) {
		return;
	}
	const selectedType = dashboardServiceTypes.find((type) => type.name.toLowerCase() === String(currentProfile.serviceType || "").trim().toLowerCase());
	if (!selectedType) {
		return;
	}
	serviceTypeSelect.value = String(selectedType.id);
	serviceTypeInput.value = String(selectedType.id);
	loadSubTypes(selectedType.id).then(() => {
		const selectedNames = new Set((currentProfile.serviceSubTypes || []).map((value) => String(value).trim().toLowerCase()));
		dashboardSelectedSubTypeIds = new Set();
		dashboardSubTypes.forEach((subType) => {
			if (selectedNames.has(String(subType.name || "").trim().toLowerCase())) {
				dashboardSelectedSubTypeIds.add(String(subType.id));
			}
		});
		serviceSubTypeOptions.querySelectorAll("input[type='checkbox']").forEach((checkbox) => {
			checkbox.checked = dashboardSelectedSubTypeIds.has(String(checkbox.value));
		});
	});
}

async function loadRequests() {
	const requests = await api("/api/provider/me/requests");
	document.getElementById("requests-list").innerHTML = requests.map((request) => `<div class="request-item"><strong>${request.type}</strong><span>${request.status}</span><p>${escapeHtml(request.adminNote || "")}</p></div>`).join("");
}

async function api(url, method = "GET", body = null) {
	const response = await fetch(url, { method, headers: { "Content-Type": "application/json", "Authorization": `Bearer ${token}` }, body: body ? JSON.stringify(body) : null });
	const data = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error((data.messages || ["Request failed"]).join(" "));
	return data;
}

function show(text) {
	message.textContent = text;
	message.hidden = false;
}

function escapeHtml(value) {
	return String(value || "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char]));
}
