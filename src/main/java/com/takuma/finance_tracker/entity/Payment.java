package com.takuma.finance_tracker.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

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
@Table(name = "payments")
public class Payment {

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

	@Column(name = "occurred_on", nullable = false)
	private LocalDate occurredOn;

	@Column(length = 255)
	private String description;

	@Column(name = "pay_url", length = 2048)
	private String payUrl;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "recurring_payment_id")
	private Long recurringPaymentId;

	@Column(name = "applied_year")
	private Integer appliedYear;

	@Column(name = "applied_month")
	private Integer appliedMonth;

	protected Payment() {
	}

	public static Payment create(Long userId, Long accountId, Long categoryId, Money amount, CategoryKind direction,
			LocalDate occurredOn, String description, String payUrl, Instant createdAt) {
		if (userId == null || accountId == null || categoryId == null || amount == null || direction == null
				|| occurredOn == null || createdAt == null) {
			throw new InvalidRequestException();
		}
		Payment payment = new Payment();
		payment.userId = userId;
		payment.accountId = accountId;
		payment.categoryId = categoryId;
		payment.amount = amount.amount();
		payment.direction = direction;
		payment.occurredOn = occurredOn;
		payment.description = description == null ? null : description.trim();
		payment.payUrl = payUrl;
		payment.createdAt = createdAt;
		return payment;
	}

	public static Payment createFromRecurring(Long recurringPaymentId, int appliedYear, int appliedMonth, Long userId,
			Long accountId, Long categoryId, Money amount, CategoryKind direction, LocalDate occurredOn,
			String description, String payUrl, Instant createdAt) {
		if (recurringPaymentId == null || appliedMonth < 1 || appliedMonth > 12) {
			throw new InvalidRequestException();
		}
		Payment payment = create(userId, accountId, categoryId, amount, direction, occurredOn, description, payUrl,
				createdAt);
		payment.recurringPaymentId = recurringPaymentId;
		payment.appliedYear = appliedYear;
		payment.appliedMonth = appliedMonth;
		return payment;
	}

	public Long getId() {
		return id;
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

	public LocalDate getOccurredOn() {
		return occurredOn;
	}

	public String getDescription() {
		return description;
	}

	public String getPayUrl() {
		return payUrl;
	}

	public void replaceDetails(Long accountId, Long categoryId, Money amount, CategoryKind direction,
			LocalDate occurredOn, String description, String payUrl) {
		this.accountId = accountId;
		this.categoryId = categoryId;
		this.amount = amount.amount();
		this.direction = direction;
		this.occurredOn = occurredOn;
		this.description = description == null ? null : description.trim();
		this.payUrl = payUrl;
	}

}
