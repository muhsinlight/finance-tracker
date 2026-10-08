package com.takuma.finance_tracker.core;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.takuma.finance_tracker.exception.InvalidRequestException;

public final class Money {

	private static final int SCALE = 2;

	private final BigDecimal amount;

	private Money(BigDecimal amount) {
		this.amount = amount;
	}

	public static Money of(BigDecimal raw) {
		if (raw == null || raw.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidRequestException();
		}
		return new Money(scale(raw));
	}

	public static BigDecimal scale(BigDecimal raw) {
		return raw.setScale(SCALE, RoundingMode.HALF_UP);
	}

	public BigDecimal amount() {
		return amount;
	}

}
