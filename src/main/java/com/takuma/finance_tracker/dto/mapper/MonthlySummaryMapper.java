package com.takuma.finance_tracker.dto.mapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.dto.MonthlySummaryLineResponse;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;
import com.takuma.finance_tracker.entity.MonthlySummary;
import com.takuma.finance_tracker.entity.MonthlySummaryLine;

@Component
public class MonthlySummaryMapper {

	public MonthlySummaryResponse toResponse(MonthlySummary summary, List<MonthlySummaryLine> lines) {
		List<MonthlySummaryLineResponse> lineResponses = new ArrayList<>();
		for (MonthlySummaryLine line : lines) {
			lineResponses.add(new MonthlySummaryLineResponse(line.getCategoryId(), line.getCategoryName(),
					line.getKind(), line.getTotalAmount()));
		}
		return new MonthlySummaryResponse(summary.getSummaryYear(), summary.getSummaryMonth(),
				summary.getTotalIncome(), summary.getTotalExpense(), summary.getNetAmount(), summary.getEmailedAt(),
				lineResponses);
	}

	public MonthlySummaryResponse toCurrent(int year, int month, BigDecimal totalIncome, BigDecimal totalExpense,
			BigDecimal netAmount, List<MonthlySummaryLineResponse> lines) {
		return new MonthlySummaryResponse(year, month, totalIncome, totalExpense, netAmount, null, lines);
	}

	public MonthlySummaryLineResponse toLine(Long categoryId, String categoryName, CategoryKind kind,
			BigDecimal totalAmount) {
		return new MonthlySummaryLineResponse(categoryId, categoryName, kind, totalAmount);
	}

}
