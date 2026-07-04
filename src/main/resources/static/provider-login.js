const sendForm = document.getElementById("login-send-form");
const loginForm = document.getElementById("login-form");
const loginMsg = document.getElementById("login-message");

sendForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	await post("/api/provider-auth/send-otp", { phone: loginPhone(), purpose: "LOGIN_PROVIDER" });
	show("OTP sent. Check backend console in development mode.");
	loginForm.hidden = false;
});

loginForm.addEventListener("submit", async (event) => {
	event.preventDefault();
	const data = await post("/api/provider-auth/login", {
		phone: loginPhone(),
		otp: document.getElementById("login-otp").value
	});
	localStorage.setItem("providerToken", data.token);
	localStorage.setItem("providerRole", data.role);
	location.href = data.role === "ADMIN" ? "/admin/providers" : "/provider-dashboard";
});

async function post(url, body) {
	const response = await fetch(url, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
	const data = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error((data.messages || ["Request failed"]).join(" "));
	return data;
}

function show(text) {
	loginMsg.textContent = text;
	loginMsg.hidden = false;
}

function loginPhone() {
	return buildInternationalPhone(
		document.getElementById("login-phone").value,
		document.getElementById("login-country-code").value
	);
}

function buildInternationalPhone(value, countryCode) {
	const raw = String(value || "").trim();
	if (raw.startsWith("+")) {
		return "+" + raw.slice(1).replace(/\D/g, "");
	}
	const local = raw.replace(/\D/g, "").replace(/^0+/, "");
	return `${countryCode}${local}`;
}
