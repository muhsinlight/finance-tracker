package com.takuma.finance_tracker.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.takuma.finance_tracker.core.CategoryKind;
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
@Table(name = "recurring_payments")
public class RecurringPayment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "account_id", nullable = false)
	private Long accountId;

	@Column(name = "category_id", nullable = false)
	private Long categoryId;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private CategoryKind direction;

	@Column(name = "day_of_month", nullable = false)
	private int dayOfMonth;

	@Column(length = 255)
	private String description;

	@Column(name = "pay_url", length = 2048)
	private String payUrl;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "last_applied_year")
	private Integer lastAppliedYear;

	@Column(name = "last_applied_month")
	private Integer lastAppliedMonth;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected RecurringPayment() {
	}

	public static RecurringPayment create(Long userId, Long accountId, Long categoryId, Money amount,
			CategoryKind direction, int dayOfMonth, String description, String payUrl, Instant createdAt) {
		if (userId == null || accountId == null || categoryId == null || amount == null || direction == null
				|| createdAt == null || dayOfMonth < 1 || dayOfMonth > 31) {
			throw new InvalidRequestException();
		}
		RecurringPayment payment = new RecurringPayment();
		payment.userId = userId;
		payment.accountId = accountId;
		payment.categoryId = categoryId;
		payment.amount = amount.amount();
		payment.direction = direction;
		payment.dayOfMonth = dayOfMonth;
		payment.description = description == null ? null : description.trim();
		payment.payUrl = payUrl;
		payment.active = true;
		payment.createdAt = createdAt;
		return payment;
	}

	public void replace(Long accountId, Long categoryId, Money amount, CategoryKind direction, int dayOfMonth,
			String description, String payUrl, boolean active) {
		if (accountId == null || categoryId == null || amount == null || direction == null || dayOfMonth < 1
				|| dayOfMonth > 31) {
			throw new InvalidRequestException();
		}
		this.accountId = accountId;
		this.categoryId = categoryId;
		this.amount = amount.amount();
		this.direction = direction;
		this.dayOfMonth = dayOfMonth;
		this.description = description == null ? null : description.trim();
		this.payUrl = payUrl;
		this.active = active;
	}

	public boolean alreadyApplied(int year, int month) {
		return lastAppliedYear != null && lastAppliedYear == year && lastAppliedMonth != null
				&& lastAppliedMonth == month;
	}

	public void markApplied(int year, int month) {
		this.lastAppliedYear = year;
		this.lastAppliedMonth = month;
	}

	public Long getId() {
		return id;
	}

	public Long getUserId() {
		return userId;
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
