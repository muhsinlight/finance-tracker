package com.takuma.finance_tracker.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "monthly_summaries")
public class MonthlySummary {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "summary_year", nullable = false)
	private int summaryYear;

	@Column(name = "summary_month", nullable = false)
	private int summaryMonth;

	@Column(name = "total_income", nullable = false, precision = 19, scale = 2)
	private BigDecimal totalIncome;

	@Column(name = "total_expense", nullable = false, precision = 19, scale = 2)
	private BigDecimal totalExpense;

	@Column(name = "net_amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal netAmount;

	@Column(name = "emailed_at")
	private Instant emailedAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected MonthlySummary() {
	}

	public Long getId() {
		return id;
	}

	public Long getUserId() {
		return userId;
	}

	public int getSummaryYear() {
		return summaryYear;
	}

	public int getSummaryMonth() {
		return summaryMonth;
	}

	public BigDecimal getTotalIncome() {
		return totalIncome;
	}

	public BigDecimal getTotalExpense() {
		return totalExpense;
	}

	public BigDecimal getNetAmount() {
		return netAmount;
	}

	public Instant getEmailedAt() {
		return emailedAt;
	}

	public void markEmailed(Instant emailedAt) {
		this.emailedAt = emailedAt;
	}

	public static MonthlySummary create(Long userId, int year, int month, BigDecimal totalIncome, BigDecimal totalExpense,
			BigDecimal netAmount, Instant createdAt) {
		MonthlySummary summary = new MonthlySummary();
		summary.userId = userId;
		summary.summaryYear = year;
		summary.summaryMonth = month;
		summary.totalIncome = totalIncome;
		summary.totalExpense = totalExpense;
		summary.netAmount = netAmount;
		summary.createdAt = createdAt;
		return summary;
	}

}
