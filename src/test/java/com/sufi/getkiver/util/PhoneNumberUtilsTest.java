package com.sufi.getkiver.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PhoneNumberUtilsTest {

	@Test
	void picksFirstValidPhoneFromDelimitedOsmValue() {
		assertThat(PhoneNumberUtils.pickPrimaryPhone("+91-99103-14818;+91-87430-93083"))
				.isEqualTo("+919910314818");
	}

	@Test
	void prefixesPlainIndianMobileNumber() {
		assertThat(PhoneNumberUtils.pickPrimaryPhone("99103 14818"))
				.isEqualTo("+919910314818");
	}

	@Test
	void preservesInternationalCountryCode() {
		assertThat(PhoneNumberUtils.pickPrimaryPhone("+44 (20) 7946 0958"))
				.isEqualTo("+442079460958");
	}

	@Test
	void returnsNullWhenNoValidPhoneExists() {
		assertThat(PhoneNumberUtils.pickPrimaryPhone("office phone unavailable"))
				.isNull();
	}
}
