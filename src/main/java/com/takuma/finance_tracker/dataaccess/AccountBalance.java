package com.takuma.finance_tracker.dataaccess;

import java.math.BigDecimal;

public record AccountBalance(Long accountId, BigDecimal balance) {
}
