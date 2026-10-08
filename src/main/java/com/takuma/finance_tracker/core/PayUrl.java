package com.takuma.finance_tracker.core;

import com.takuma.finance_tracker.exception.InvalidRequestException;

public final class PayUrl {

	private PayUrl() {
	}

	public static String normalize(String raw) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String trimmed = raw.trim();
		if (trimmed.length() > 2048) {
			throw new InvalidRequestException();
		}
		if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
			throw new InvalidRequestException();
		}
		return trimmed;
	}

}
