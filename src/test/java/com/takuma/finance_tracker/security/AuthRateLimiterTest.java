package com.takuma.finance_tracker.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

class AuthRateLimiterTest {

	@Test
	void expiredWindowsAreDropped() {
		AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-10-08T07:00:00Z"));
		Clock clock = new Clock() {
			@Override
			public ZoneOffset getZone() {
				return ZoneOffset.UTC;
			}

			@Override
			public Clock withZone(java.time.ZoneId zone) {
				return this;
			}

			@Override
			public Instant instant() {
				return now.get();
			}
		};
		AuthRateLimiter limiter = new AuthRateLimiter(clock, 1, 60);
		assertTrue(limiter.tryConsume("10.0.0.1"));
		assertFalse(limiter.tryConsume("10.0.0.1"));
		assertTrue(limiter.tryConsume("10.0.0.2"));
		assertEquals(2, limiter.windowCount());

		now.set(Instant.parse("2026-10-08T07:02:00Z"));
		assertTrue(limiter.tryConsume("10.0.0.2"));
		assertEquals(1, limiter.windowCount());
	}

}
