package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;

import com.takuma.finance_tracker.core.CategoryKind;

public class RecurringPaymentResponse {

	private final Long id;
	private final Long accountId;
	private final Long categoryId;
	private final BigDecimal amount;
	private final CategoryKind direction;
	private final int dayOfMonth;
	private final String description;
	private final String payUrl;
	private final boolean active;
	private final Integer lastAppliedYear;
	private final Integer lastAppliedMonth;

	public RecurringPaymentResponse(Long id, Long accountId, Long categoryId, BigDecimal amount, CategoryKind direction,
			int dayOfMonth, String description, String payUrl, boolean active, Integer lastAppliedYear,
			Integer lastAppliedMonth) {
		this.id = id;
		this.accountId = accountId;
		this.categoryId = categoryId;
		this.amount = amount;
		this.direction = direction;
		this.dayOfMonth = dayOfMonth;
		this.description = description;
		this.payUrl = payUrl;
		this.active = active;
		this.lastAppliedYear = lastAppliedYear;
		this.lastAppliedMonth = lastAppliedMonth;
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

	public int getDayOfMonth() {
		return dayOfMonth;
	}

	public String getDescription() {
		return description;
	}

	public String getPayUrl() {
		return payUrl;
	}

	public boolean isActive() {
		return active;
	}

	public Integer getLastAppliedYear() {
		return lastAppliedYear;
	}

	public Integer getLastAppliedMonth() {
		return lastAppliedMonth;
	}

}
