package com.takuma.finance_tracker.security;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AllowedEmails {

	private final Set<String> emails;
	private final boolean allowAny;

	public AllowedEmails(@Value("${finance.auth.allowed-emails:}") String allowedEmails) {
		Set<String> values = new HashSet<>();
		boolean any = false;
		for (String part : allowedEmails.split(",")) {
			if (part == null || part.isBlank()) {
				continue;
			}
			String value = part.trim().toLowerCase();
			if ("*".equals(value)) {
				any = true;
				continue;
			}
			values.add(value);
		}
		this.emails = Set.copyOf(values);
		this.allowAny = any;
	}

	public boolean contains(String email) {
		if (allowAny) {
			return true;
		}
		if (email == null) {
			return false;
		}
		return emails.contains(email.trim().toLowerCase());
	}

}
