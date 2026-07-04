const adminToken = localStorage.getItem("providerToken");
const adminList = document.getElementById("admin-list");
const adminMessage = document.getElementById("admin-message");
if (!adminToken) show("Login as an ADMIN provider user first. Set ADMIN_PHONE in environment, request OTP, then login.");

document.querySelectorAll("[data-view]").forEach((button) => {
	button.addEventListener("click", () => loadView(button.dataset.view));
});

document.getElementById("admin-search").addEventListener("submit", (event) => {
	event.preventDefault();
	loadProviders(document.getElementById("admin-query").value);
});

loadView(pathView());

function pathView() {
	if (location.pathname.includes("mobile-verifications")) return "mobile-verifications";
	if (location.pathname.includes("claims")) return "claims";
	if (location.pathname.includes("update")) return "updates";
	if (location.pathname.includes("verification")) return "registrations";
	return "providers";
}

async function loadView(view) {
	if (view === "providers") return loadProviders("");
	if (view === "mobile-verifications") return loadMobileVerifications();
	const endpoint = view === "registrations" ? "/api/admin/provider-registrations" : view === "claims" ? "/api/admin/provider-claims" : "/api/admin/provider-update-requests";
	const rows = await api(endpoint);
	adminList.innerHTML = rows.map((row) => requestCard(view, row)).join("");
	bindDecisionButtons();
}

async function loadMobileVerifications() {
	const rows = await api("/api/admin/mobile-verifications");
	adminList.innerHTML = rows.map((row) => mobileVerificationCard(row)).join("");
	bindMobileVerificationButtons();
}

async function loadProviders(query) {
	const rows = await api(`/api/admin/providers${query ? `?query=${encodeURIComponent(query)}` : ""}`);
	adminList.innerHTML = rows.map((provider) => `<article class="provider-card"><h3>${escapeHtml(provider.businessName)}</h3><p>${escapeHtml(provider.primaryPhone || "")}</p><p>${escapeHtml(provider.serviceType || "")} | ${provider.source} | ${provider.verificationStatus}</p><div class="actions"><button class="action secondary" data-action="/api/admin/providers/${provider.id}/suspend">Suspend</button><button class="action" data-action="/api/admin/providers/${provider.id}/activate">Activate</button></div></article>`).join("");
	bindProviderButtons();
}

function requestCard(view, row) {
	const data = row.submittedDataJson || row.changedFieldsJson || "{}";
	const approve = view === "registrations" ? `/api/admin/provider-registrations/${row.id}/approve` : view === "claims" ? `/api/admin/provider-claims/${row.id}/approve` : `/api/admin/provider-update-requests/${row.id}/approve`;
	const reject = view === "registrations" ? `/api/admin/provider-registrations/${row.id}/reject` : view === "claims" ? `/api/admin/provider-claims/${row.id}/reject` : `/api/admin/provider-update-requests/${row.id}/reject`;
	return `<article class="provider-card"><h3>${view.toUpperCase()} #${row.id}</h3><pre class="json-box">${escapeHtml(data)}</pre><label><span>Rejection note</span><input data-note="${row.id}" placeholder="Reason or note"></label><div class="actions"><button class="action" data-action="${approve}">Approve</button><button class="action secondary" data-reject="${reject}" data-id="${row.id}">Reject</button></div></article>`;
}

function mobileVerificationCard(row) {
	return `<article class="provider-card">
		<h3>Request #${row.id}</h3>
		<p><strong>Mobile:</strong> ${escapeHtml(row.phoneNumber)}</p>
		<p><strong>Code:</strong> ${escapeHtml(row.verificationCode)}</p>
		<p><strong>Status:</strong> ${escapeHtml(row.status)}</p>
		<p><strong>Created:</strong> ${escapeHtml(row.createdAt || "")}</p>
		<p><strong>Expiry:</strong> ${escapeHtml(row.expiresAt || "")}</p>
		<p><strong>Provider registration session:</strong> ${escapeHtml(row.providerRegistrationSessionId || "")}</p>
		<label><span>Rejection reason</span><input data-mobile-note="${row.id}" placeholder="Reason"></label>
		<div class="actions">
			<button class="action" data-mobile-approve="/api/admin/mobile-verifications/${row.id}/approve">Mark Mobile Verified</button>
			<button class="action secondary" data-mobile-reject="/api/admin/mobile-verifications/${row.id}/reject" data-id="${row.id}">Reject</button>
		</div>
	</article>`;
}

function bindDecisionButtons() {
	document.querySelectorAll("[data-action]").forEach((button) => button.addEventListener("click", async () => {
		await api(button.dataset.action, "PUT");
		show("Action completed.");
		loadView(pathView());
	}));
	document.querySelectorAll("[data-reject]").forEach((button) => button.addEventListener("click", async () => {
		const note = document.querySelector(`[data-note="${button.dataset.id}"]`)?.value || "";
		await api(button.dataset.reject, "PUT", { note });
		show("Request rejected.");
		loadView(pathView());
	}));
}

function bindProviderButtons() {
	document.querySelectorAll("[data-action]").forEach((button) => button.addEventListener("click", async () => {
		await api(button.dataset.action, "PUT", {});
		show("Provider updated.");
		loadProviders(document.getElementById("admin-query").value);
	}));
}

function bindMobileVerificationButtons() {
	document.querySelectorAll("[data-mobile-approve]").forEach((button) => button.addEventListener("click", async () => {
		await api(button.dataset.mobileApprove, "PUT");
		show("Mobile verification approved.");
		loadMobileVerifications();
	}));
	document.querySelectorAll("[data-mobile-reject]").forEach((button) => button.addEventListener("click", async () => {
		const reason = document.querySelector(`[data-mobile-note="${button.dataset.id}"]`)?.value || "";
		await api(button.dataset.mobileReject, "PUT", { reason });
		show("Mobile verification rejected.");
		loadMobileVerifications();
	}));
}

async function api(url, method = "GET", body = null) {
	const response = await fetch(url, { method, headers: { "Content-Type": "application/json", "Authorization": `Bearer ${adminToken}` }, body: body ? JSON.stringify(body) : null });
	const data = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error((data.messages || ["Request failed"]).join(" "));
	return data;
}

function show(text) {
	adminMessage.textContent = text;
	adminMessage.hidden = false;
}

function escapeHtml(value) {
	return String(value || "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char]));
}
