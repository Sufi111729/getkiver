const API_BASE_URL = window.API_BASE_URL || window.location.origin;
const API_TIMEOUT_MS = 30000;
const IS_DEVELOPMENT = ["localhost", "127.0.0.1", ""].includes(window.location.hostname);

async function apiRequest(path, { method = "GET", body = null, headers = {} } = {}) {
	const controller = new AbortController();
	const timeoutId = window.setTimeout(() => controller.abort(), API_TIMEOUT_MS);
	const options = { method, headers: { ...headers } };
	if (body !== null) {
		options.headers["Content-Type"] = "application/json";
		options.body = JSON.stringify(body);
	}
	options.signal = controller.signal;

	try {
		const response = await fetch(`${API_BASE_URL}${path}`, options);
		const { data, parseError, rawText } = await readResponseBody(response);

		if (!response.ok) {
			const message = errorMessageFromResponse(data, response.status);
			const error = new Error(message);
			error.status = response.status;
			error.data = data;
			if (IS_DEVELOPMENT && parseError) {
				console.warn("API returned non-JSON error response", { path, status: response.status, rawText });
			}
			throw error;
		}

		if (parseError) {
			if (IS_DEVELOPMENT) {
				console.warn("API returned invalid JSON", { path, status: response.status, rawText });
			}
			throw new Error("Invalid response from server. Please try again.");
		}

		return data;
	} catch (error) {
		if (error.name === "AbortError") {
			throw new Error("Request timed out. Please try again.");
		}
		if (error instanceof TypeError) {
			if (IS_DEVELOPMENT) {
				console.warn("Network request failed", { path, error });
			}
			throw new Error("Unable to connect to the server. Please check your connection and try again.");
		}
		throw error;
	} finally {
		window.clearTimeout(timeoutId);
	}
}

async function readResponseBody(response) {
	const rawText = await response.text().catch(() => "");
	if (!rawText) {
		return { data: {}, parseError: false, rawText: "" };
	}
	try {
		return { data: JSON.parse(rawText), parseError: false, rawText };
	} catch (error) {
		return { data: {}, parseError: true, rawText };
	}
}

function errorMessageFromResponse(data, status) {
	if (data && typeof data.message === "string" && data.message.trim()) {
		return data.message.trim();
	}
	if (data && Array.isArray(data.messages) && data.messages.length > 0) {
		return data.messages.filter(Boolean).join(" ");
	}
	if (status === 404) {
		return "The requested resource was not found.";
	}
	if (status >= 500) {
		return "Unable to process request. Please try again.";
	}
	return "Request failed. Please try again.";
}

async function getServiceTypes() {
	return apiRequest("/api/service-types");
}

async function getServiceSubTypes(serviceTypeId) {
	return apiRequest(`/api/service-sub-types?serviceTypeId=${encodeURIComponent(serviceTypeId)}`);
}

async function searchProviders(params) {
	const query = new URLSearchParams();
	if (params.serviceType) query.set("serviceType", params.serviceType);
	if (params.subType) query.set("subType", params.subType);
	if (params.latitude != null) query.set("lat", params.latitude);
	if (params.longitude != null) query.set("lon", params.longitude);
	if (params.radiusKm != null) query.set("radiusKm", params.radiusKm);
	return apiRequest(`/api/providers/nearby?${query.toString()}`);
}

window.KiverApi = {
	API_BASE_URL,
	apiRequest,
	getServiceTypes,
	getServiceSubTypes,
	searchProviders
};
