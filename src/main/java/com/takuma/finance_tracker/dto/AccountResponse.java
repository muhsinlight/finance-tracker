package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;

import com.takuma.finance_tracker.core.AccountType;
import com.takuma.finance_tracker.core.CurrencyCode;

public class AccountResponse {

	private final Long id;
	private final String name;
	private final AccountType type;
	private final CurrencyCode currency;
	private final BigDecimal openingBalance;
	private final BigDecimal balance;

	public AccountResponse(Long id, String name, AccountType type, CurrencyCode currency, BigDecimal openingBalance,
			BigDecimal balance) {
		this.id = id;
		this.name = name;
		this.type = type;
		this.currency = currency;
		this.openingBalance = openingBalance;
		this.balance = balance;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public AccountType getType() {
		return type;
	}

	public CurrencyCode getCurrency() {
		return currency;
	}

	public BigDecimal getOpeningBalance() {
		return openingBalance;
	}

	public BigDecimal getBalance() {
		return balance;
	}

}
