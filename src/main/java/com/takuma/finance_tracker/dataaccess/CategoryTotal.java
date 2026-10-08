package com.takuma.finance_tracker.dataaccess;

import java.math.BigDecimal;

import com.takuma.finance_tracker.core.CategoryKind;

public record CategoryTotal(Long categoryId, CategoryKind direction, BigDecimal total) {
}
