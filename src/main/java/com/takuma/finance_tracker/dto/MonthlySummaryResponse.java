package com.takuma.finance_tracker.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class MonthlySummaryResponse {

	private final int year;
	private final int month;
	private final BigDecimal totalIncome;
	private final BigDecimal totalExpense;
	private final BigDecimal netAmount;
	private final Instant emailedAt;
	private final List<MonthlySummaryLineResponse> lines;

	public MonthlySummaryResponse(int year, int month, BigDecimal totalIncome, BigDecimal totalExpense,
			BigDecimal netAmount, Instant emailedAt, List<MonthlySummaryLineResponse> lines) {
		this.year = year;
		this.month = month;
		this.totalIncome = totalIncome;
		this.totalExpense = totalExpense;
		this.netAmount = netAmount;
		this.emailedAt = emailedAt;
		this.lines = lines;
	}

	public int getYear() {
		return year;
	}

	public int getMonth() {
		return month;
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

	public List<MonthlySummaryLineResponse> getLines() {
		return lines;
	}

}
