package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;

import com.takuma.finance_tracker.core.CategoryKind;

public class MonthlySummaryLineResponse {

	private final Long categoryId;
	private final String categoryName;
	private final CategoryKind kind;
	private final BigDecimal totalAmount;

	public MonthlySummaryLineResponse(Long categoryId, String categoryName, CategoryKind kind, BigDecimal totalAmount) {
		this.categoryId = categoryId;
		this.categoryName = categoryName;
		this.kind = kind;
		this.totalAmount = totalAmount;
	}

	public Long getCategoryId() {
		return categoryId;
	}

	public String getCategoryName() {
		return categoryName;
	}

	public CategoryKind getKind() {
		return kind;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

}
