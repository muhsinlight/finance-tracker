package com.takuma.finance_tracker.security;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AuthRateLimiter {

	private final Clock clock;
	private final int maxRequests;
	private final long windowSeconds;
	private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

	public AuthRateLimiter(Clock clock,
			@Value("${finance.auth.rate-limit.max-requests:30}") int maxRequests,
			@Value("${finance.auth.rate-limit.window-seconds:60}") long windowSeconds) {
		this.clock = clock;
		this.maxRequests = maxRequests;
		this.windowSeconds = windowSeconds;
	}

	public boolean tryConsume(String clientKey) {
		Instant now = clock.instant();
		evictExpired(now);
		Window window = windows.compute(clientKey, (key, existing) -> {
			if (existing == null || now.isAfter(existing.resetAt)) {
				return new Window(1, now.plusSeconds(windowSeconds));
			}
			existing.count++;
			return existing;
		});
		return window.count <= maxRequests;
	}

	int windowCount() {
		return windows.size();
	}

	private void evictExpired(Instant now) {
		windows.entrySet().removeIf(entry -> now.isAfter(entry.getValue().resetAt));
	}

	private static final class Window {

		private int count;
		private final Instant resetAt;

		private Window(int count, Instant resetAt) {
			this.count = count;
			this.resetAt = resetAt;
		}
	}

}
