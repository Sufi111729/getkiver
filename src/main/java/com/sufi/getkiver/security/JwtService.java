package com.sufi.getkiver.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.ProviderUserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class JwtService {

	private static final String HMAC_ALGORITHM = "HmacSHA256";
	private final ObjectMapper objectMapper;
	private final String secret;
	private final long expirationMinutes;

	public JwtService(
			ObjectMapper objectMapper,
			@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
		this.objectMapper = objectMapper;
		this.secret = secret;
		this.expirationMinutes = expirationMinutes;
	}

	public String createToken(ProviderUser user) {
		try {
			Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
			Map<String, Object> claims = new LinkedHashMap<>();
			claims.put("sub", user.getId());
			claims.put("phone", user.getPhone());
			claims.put("role", user.getRole().name());
			claims.put("exp", Instant.now().plusSeconds(expirationMinutes * 60).getEpochSecond());

			String headerPart = encodeJson(header);
			String claimsPart = encodeJson(claims);
			String signature = sign(headerPart + "." + claimsPart);
			return headerPart + "." + claimsPart + "." + signature;
		} catch (Exception ex) {
			throw new IllegalStateException("Unable to create JWT", ex);
		}
	}

	public Optional<ProviderPrincipal> parseToken(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length != 3 || !sign(parts[0] + "." + parts[1]).equals(parts[2])) {
				return Optional.empty();
			}
			Map<String, Object> claims = objectMapper.readValue(decode(parts[1]), new TypeReference<>() {
			});
			Number exp = (Number) claims.get("exp");
			if (exp == null || exp.longValue() < Instant.now().getEpochSecond()) {
				return Optional.empty();
			}
			Number userId = (Number) claims.get("sub");
			String phone = (String) claims.get("phone");
			String role = (String) claims.get("role");
			return Optional.of(new ProviderPrincipal(userId.longValue(), phone, ProviderUserRole.valueOf(role)));
		} catch (Exception ex) {
			return Optional.empty();
		}
	}

	private String encodeJson(Object value) throws Exception {
		return Base64.getUrlEncoder().withoutPadding()
				.encodeToString(objectMapper.writeValueAsBytes(value));
	}

	private byte[] decode(String value) {
		return Base64.getUrlDecoder().decode(value);
	}

	private String sign(String value) throws Exception {
		Mac mac = Mac.getInstance(HMAC_ALGORITHM);
		mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
		return Base64.getUrlEncoder().withoutPadding()
				.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
	}
}
