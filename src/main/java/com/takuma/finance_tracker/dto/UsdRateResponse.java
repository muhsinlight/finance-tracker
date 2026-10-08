package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class UsdRateResponse {

	private final BigDecimal tryPerUsd;
	private final LocalDate bulletinDate;
	private final String source;

	public UsdRateResponse(BigDecimal tryPerUsd, LocalDate bulletinDate, String source) {
		this.tryPerUsd = tryPerUsd;
		this.bulletinDate = bulletinDate;
		this.source = source;
	}

	public BigDecimal getTryPerUsd() {
		return tryPerUsd;
	}

	public LocalDate getBulletinDate() {
		return bulletinDate;
	}

	public String getSource() {
		return source;
	}

}
