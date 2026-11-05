package com.takuma.finance_tracker.entity;

import java.math.BigDecimal;

import com.takuma.finance_tracker.core.CategoryKind;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "monthly_summary_lines")
public class MonthlySummaryLine {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "monthly_summary_id", nullable = false)
	private Long monthlySummaryId;

	@Column(name = "category_id", nullable = false)
	private Long categoryId;

	@Column(name = "category_name", nullable = false, length = 80)
	private String categoryName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private CategoryKind kind;

	@Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal totalAmount;

	protected MonthlySummaryLine() {
	}

	public static MonthlySummaryLine create(Long monthlySummaryId, Long categoryId, String categoryName,
			CategoryKind kind, BigDecimal totalAmount) {
		MonthlySummaryLine line = new MonthlySummaryLine();
		line.monthlySummaryId = monthlySummaryId;
		line.categoryId = categoryId;
		line.categoryName = categoryName;
		line.kind = kind;
		line.totalAmount = totalAmount;
		return line;
	}

	public Long getMonthlySummaryId() {
		return monthlySummaryId;
	}

	public Long getCategoryId() {
		return categoryId;
	}

	public String getCategoryName() {
		return categoryName;
	}

	public CategoryKind getKind() {
		return kind;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

}
