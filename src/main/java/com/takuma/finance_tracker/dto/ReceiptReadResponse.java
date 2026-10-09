package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ReceiptReadResponse {

	private final String merchant;
	private final LocalDate occurredOn;
	private final BigDecimal amount;
	private final String text;

	public ReceiptReadResponse(String merchant, LocalDate occurredOn, BigDecimal amount, String text) {
		this.merchant = merchant;
		this.occurredOn = occurredOn;
		this.amount = amount;
		this.text = text;
	}

	public String getMerchant() {
		return merchant;
	}

	public LocalDate getOccurredOn() {
		return occurredOn;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getText() {
		return text;
	}

}
