package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.takuma.finance_tracker.core.CategoryKind;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreatePaymentRequest(
		@NotNull Long accountId,
		@NotNull Long categoryId,
		@NotNull @DecimalMin("0.01") @DecimalMax("99999999999999999.99") BigDecimal amount,
		@NotNull CategoryKind direction,
		@NotNull LocalDate occurredOn,
		@Size(max = 255) String description,
		@Size(max = 2048) String payUrl) {
}
