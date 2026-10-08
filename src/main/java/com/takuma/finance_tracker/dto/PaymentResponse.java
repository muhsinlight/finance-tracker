package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.takuma.finance_tracker.core.CategoryKind;

public class PaymentResponse {

	private final Long id;
	private final Long accountId;
	private final Long categoryId;
	private final BigDecimal amount;
	private final CategoryKind direction;
	private final LocalDate occurredOn;
	private final String description;
	private final String payUrl;

	public PaymentResponse(Long id, Long accountId, Long categoryId, BigDecimal amount, CategoryKind direction,
			LocalDate occurredOn, String description, String payUrl) {
		this.id = id;
		this.accountId = accountId;
		this.categoryId = categoryId;
		this.amount = amount;
		this.direction = direction;
		this.occurredOn = occurredOn;
		this.description = description;
		this.payUrl = payUrl;
	}

	public Long getId() {
		return id;
	}

	public Long getAccountId() {
		return accountId;
	}

	public Long getCategoryId() {
		return categoryId;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public CategoryKind getDirection() {
		return direction;
	}

	public LocalDate getOccurredOn() {
		return occurredOn;
	}

	public String getDescription() {
		return description;
	}

	public String getPayUrl() {
		return payUrl;
	}

}
