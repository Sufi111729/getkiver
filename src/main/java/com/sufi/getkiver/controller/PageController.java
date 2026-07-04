package com.sufi.getkiver.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

	@GetMapping("/partner")
	public String partner() {
		return "forward:/partner.html";
	}

	@GetMapping("/claim-listing")
	public String claimListing() {
		return "forward:/claim-listing.html";
	}

	@GetMapping("/provider-login")
	public String providerLogin() {
		return "forward:/provider-login.html";
	}

	@GetMapping("/provider-dashboard")
	public String providerDashboard() {
		return "forward:/provider-dashboard.html";
	}

	@GetMapping({
			"/admin/provider-verifications",
			"/admin/mobile-verifications",
			"/admin/provider-claims",
			"/admin/provider-update-requests",
			"/admin/providers"
	})
	public String admin() {
		return "forward:/admin.html";
	}
}
