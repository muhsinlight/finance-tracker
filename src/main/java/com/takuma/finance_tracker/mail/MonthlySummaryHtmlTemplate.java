package com.takuma.finance_tracker.mail;

import java.util.Map;

import com.takuma.finance_tracker.dto.MonthlySummaryLineResponse;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;

public final class MonthlySummaryHtmlTemplate {

	private MonthlySummaryHtmlTemplate() {
	}

	public static String render(MonthlySummaryResponse summary) {
		StringBuilder rows = new StringBuilder();
		for (MonthlySummaryLineResponse line : summary.getLines()) {
			rows.append(MailHtml.render("monthly-summary-row.html", Map.of(
					"categoryName", text(line.getCategoryName()),
					"kind", text(line.getKind()),
					"totalAmount", text(line.getTotalAmount()))));
		}
		String html = MailHtml.render("monthly-summary.html", Map.of(
				"year", text(summary.getYear()),
				"month", padMonth(summary.getMonth()),
				"totalIncome", text(summary.getTotalIncome()),
				"totalExpense", text(summary.getTotalExpense()),
				"netAmount", text(summary.getNetAmount())));
		return MailHtml.insert(html, "rows", rows.toString());
	}

	private static String padMonth(int month) {
		return month < 10 ? "0" + month : Integer.toString(month);
	}

	private static String text(Object value) {
		return value == null ? "" : value.toString();
	}

}
