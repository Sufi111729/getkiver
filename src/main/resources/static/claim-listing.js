const searchForm = document.getElementById("claim-search-form");
const claimResults = document.getElementById("claim-results");
const claimFlow = document.getElementById("claim-flow");
const claimOtpForm = document.getElementById("claim-otp-form");
const claimVerifyForm = document.getElementById("claim-verify-form");
const claimForm = document.getElementById("claim-form");
const claimMessage = document.getElementById("claim-message");
const params = new URLSearchParams(location.search);
let selectedProvider = null;
let verifiedMobile = null;

if (params.get("providerId")) {
	loadProvider(params.get("providerId"));
}

searchForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	const providers = await get(`/api/providers/search-existing?query=${encodeURIComponent(document.getElementById("claim-query").value)}`);
	renderResults(providers);
});

claimOtpForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	await post("/api/provider-auth/send-otp", { phone: claimPhone(), purpose: "CLAIM_LISTING" });
	show("OTP sent. Check backend console in development mode.");
	claimVerifyForm.hidden = false;
});

claimVerifyForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	await post("/api/provider-auth/verify-otp", { phone: claimPhone(), otp: document.getElementById("claim-otp").value, purpose: "CLAIM_LISTING" });
	verifiedMobile = claimPhone();
	claimOtpForm.hidden = true;
	claimVerifyForm.hidden = true;
	claimForm.hidden = false;
	fillClaimForm(selectedProvider);
	show("Mobile verified. Submit corrected business details.");
});

claimForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	const data = Object.fromEntries(new FormData(claimForm).entries());
	data.mobileNumber = verifiedMobile;
	data.whatsappNumber = buildOptionalInternationalPhone(data.whatsappNumber, data.whatsappCountryCode);
	data.latitude = Number(data.latitude);
	data.longitude = Number(data.longitude);
	data.serviceRadiusKm = data.serviceRadiusKm ? Number(data.serviceRadiusKm) : null;
	data.serviceSubTypes = data.serviceSubTypes.split(",").map((item) => item.trim()).filter(Boolean);
	data.workPhotoUrls = [];
	await post(`/api/providers/${selectedProvider.id}/claim`, data);
	claimForm.hidden = true;
	show("Claim request submitted. Admin approval is required before public changes appear.");
});

async function loadProvider(id) {
	selectedProvider = await get(`/api/providers/${id}`);
	renderResults([selectedProvider]);
	selectProvider(selectedProvider);
}

function renderResults(providers) {
	claimResults.innerHTML = "";
	providers.forEach((provider) => {
		const card = document.createElement("article");
		card.className = "provider-card";
		card.innerHTML = `<h3>${escapeHtml(provider.businessName)}</h3><p>${escapeHtml(provider.serviceType || "")}</p><p>${escapeHtml(provider.address || "Address not available")}</p>`;
		const button = document.createElement("button");
		button.className = "button primary";
		button.type = "button";
		button.textContent = "Select Listing";
		button.addEventListener("click", () => selectProvider(provider));
		card.appendChild(button);
		claimResults.appendChild(card);
	});
}

function selectProvider(provider) {
	selectedProvider = provider;
	claimFlow.hidden = false;
	claimFlow.scrollIntoView({ behavior: "smooth" });
}

function fillClaimForm(provider) {
	claimForm.businessName.value = provider.businessName || "";
	claimForm.serviceType.value = provider.serviceType || "";
	claimForm.serviceSubTypes.value = (provider.serviceSubTypes || []).join(", ");
	claimForm.address.value = provider.address || "";
	claimForm.latitude.value = provider.latitude || "";
	claimForm.longitude.value = provider.longitude || "";
}

async function get(url) {
	const response = await fetch(url);
	const data = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error((data.messages || ["Request failed"]).join(" "));
	return data;
}

async function post(url, body) {
	const response = await fetch(url, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
	const data = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error((data.messages || ["Request failed"]).join(" "));
	return data;
}

function show(text) {
	claimMessage.textContent = text;
	claimMessage.hidden = false;
}

function escapeHtml(value) {
	return String(value || "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char]));
}

function claimPhone() {
	return buildInternationalPhone(
		document.getElementById("claim-mobile").value,
		document.getElementById("claim-country-code").value
	);
}

function buildOptionalInternationalPhone(value, countryCode) {
	return value && value.trim() ? buildInternationalPhone(value, countryCode) : null;
}

function buildInternationalPhone(value, countryCode) {
	const raw = String(value || "").trim();
	if (raw.startsWith("+")) {
		return "+" + raw.slice(1).replace(/\D/g, "");
	}
	const local = raw.replace(/\D/g, "").replace(/^0+/, "");
	return `${countryCode}${local}`;
}
