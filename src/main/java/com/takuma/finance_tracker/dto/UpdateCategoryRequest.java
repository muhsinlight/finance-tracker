package com.takuma.finance_tracker.dto;

import com.takuma.finance_tracker.core.CategoryKind;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest(
		@NotBlank @Size(max = 80) String name,
		@NotNull CategoryKind kind,
		@Size(max = 2048) String payUrl) {
}
