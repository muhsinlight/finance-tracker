package com.takuma.finance_tracker.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.takuma.finance_tracker.core.AccountType;
import com.takuma.finance_tracker.core.CurrencyCode;
import com.takuma.finance_tracker.core.Money;
import com.takuma.finance_tracker.exception.InvalidRequestException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class Account {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 80)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private AccountType type;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 3)
	private CurrencyCode currency;

	@Column(name = "opening_balance", nullable = false, precision = 19, scale = 2)
	private BigDecimal openingBalance;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Account() {
	}

	public static Account create(Long userId, String name, AccountType type, BigDecimal openingBalance,
			Instant createdAt) {
		if (userId == null || type == null || createdAt == null || name == null || name.isBlank()) {
			throw new InvalidRequestException();
		}
		Account account = new Account();
		account.userId = userId;
		account.name = name.trim();
		account.type = type;
		account.currency = CurrencyCode.TRY;
		account.openingBalance = openingOf(openingBalance);
		account.createdAt = createdAt;
		return account;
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

	public void replace(String name, AccountType type, BigDecimal openingBalance) {
		if (type == null || name == null || name.isBlank()) {
			throw new InvalidRequestException();
		}
		this.name = name.trim();
		this.type = type;
		if (openingBalance != null) {
			this.openingBalance = openingOf(openingBalance);
		}
	}

	private static BigDecimal openingOf(BigDecimal raw) {
		if (raw == null) {
			return Money.scale(BigDecimal.ZERO);
		}
		if (raw.compareTo(BigDecimal.ZERO) < 0) {
			throw new InvalidRequestException();
		}
		return Money.scale(raw);
	}

}
