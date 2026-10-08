package com.takuma.finance_tracker.service.support;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class PasswordChangeCodeFactory {

	private final SecureRandom random = new SecureRandom();

	public String nextCode() {
		int value = random.nextInt(1_000_000);
		return "%06d".formatted(value);
	}

}
