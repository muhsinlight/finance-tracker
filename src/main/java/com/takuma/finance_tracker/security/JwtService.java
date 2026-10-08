package com.takuma.finance_tracker.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	private final SecretKey secretKey;
	private final long expirationSeconds;
	private final Clock clock;

	public JwtService(@Value("${finance.jwt.secret}") String secret,
			@Value("${finance.jwt.expiration-seconds:86400}") long expirationSeconds, Clock clock) {
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalStateException(
					"JWT_SECRET missing or too short. Set JWT_SECRET in the project root .env (at least 32 bytes).");
		}
		this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.expirationSeconds = expirationSeconds;
		this.clock = clock;
	}

	public String createToken(AuthUser user) {
		Instant now = clock.instant();
		return Jwts.builder()
				.subject(Long.toString(user.userId()))
				.claim("email", user.email())
				.claim("tokenVersion", user.tokenVersion())
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusSeconds(expirationSeconds)))
				.signWith(secretKey)
				.compact();
	}

	public AuthUser parseToken(String token) {
		Claims claims = Jwts.parser()
				.verifyWith(secretKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
		Long userId = Long.parseLong(claims.getSubject());
		String email = claims.get("email", String.class);
		Integer tokenVersion = null;
		Object rawVersion = claims.get("tokenVersion");
		if (rawVersion instanceof Number number) {
			tokenVersion = number.intValue();
		}
		return new AuthUser(userId, email, tokenVersion);
	}

	public long expirationSeconds() {
		return expirationSeconds;
	}

}
