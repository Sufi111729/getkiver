package com.sufi.getkiver.util;

import java.util.regex.Pattern;

public final class PhoneNumberUtils {

	private static final Pattern PHONE_SPLITTER = Pattern.compile("[;,/|\\r\\n]+");
	private static final Pattern INDIAN_MOBILE = Pattern.compile("[6-9]\\d{9}");
	private static final Pattern INTERNATIONAL_PHONE = Pattern.compile("\\+\\d{7,15}");

	private PhoneNumberUtils() {
	}

	public static String pickPrimaryPhone(String rawPhone) {
		if (rawPhone == null || rawPhone.trim().isEmpty()) {
			return null;
		}

		for (String candidate : PHONE_SPLITTER.split(rawPhone)) {
			String phone = normalizeCandidate(candidate);
			if (phone == null) {
				continue;
			}
			if (INDIAN_MOBILE.matcher(phone).matches()) {
				return "+91" + phone;
			}
			if (INTERNATIONAL_PHONE.matcher(phone).matches()) {
				return phone;
			}
		}

		return null;
	}

	private static String normalizeCandidate(String candidate) {
		if (candidate == null) {
			return null;
		}

		String phone = candidate.trim().replaceAll("[^0-9+]", "");
		if (phone.isEmpty()) {
			return null;
		}

		int plusIndex = phone.indexOf('+');
		if (plusIndex >= 0) {
			phone = "+" + phone.substring(plusIndex + 1).replace("+", "");
		}

		return phone;
	}
}
