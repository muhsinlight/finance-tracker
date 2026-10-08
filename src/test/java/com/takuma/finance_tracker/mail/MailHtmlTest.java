package com.takuma.finance_tracker.mail;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.dto.MonthlySummaryLineResponse;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;

class MailHtmlTest {

	@Test
	void passwordChangeTemplateShowsTheCode() {
		String html = MailHtml.render("password-change.html", Map.of(
				"ttlMinutes", "10",
				"code", "482913"));

		assertTrue(html.contains("482913"));
		assertTrue(html.contains("10 dakika"));
		assertTrue(html.contains("width=\"100%\""));
	}

	@Test
	void monthlySummaryEscapesCategoryName() {
		MonthlySummaryLineResponse line = new MonthlySummaryLineResponse(1L, "<market>", CategoryKind.EXPENSE,
				new BigDecimal("12.50"));
		MonthlySummaryResponse summary = new MonthlySummaryResponse(2026, 3, new BigDecimal("100.00"),
				new BigDecimal("12.50"), new BigDecimal("87.50"), null, List.of(line));

		String html = MonthlySummaryHtmlTemplate.render(summary);

		assertTrue(html.contains("2026-03"));
		assertTrue(html.contains("&lt;market&gt;"));
		assertTrue(html.contains("12.50 TRY"));
		assertFalse(html.contains("<market>"));
	}

}
