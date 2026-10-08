package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;

import com.takuma.finance_tracker.core.AccountType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateAccountRequest(
		@NotBlank @Size(max = 80) String name,
		@NotNull AccountType type,
		@DecimalMin("0.00") BigDecimal openingBalance) {
}
