package com.takuma.finance_tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
		@NotBlank @Pattern(regexp = "\\d{6}") String code,
		@NotBlank @Size(min = 8, max = 72) String newPassword) {
}
