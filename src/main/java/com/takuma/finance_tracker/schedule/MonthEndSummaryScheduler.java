package com.takuma.finance_tracker.schedule;

import java.time.Clock;
import java.time.YearMonth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.service.MonthlySummaryService;

@Component
@ConditionalOnProperty(name = "finance.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class MonthEndSummaryScheduler {

	private final MonthlySummaryService monthlySummaryService;
	private final Clock clock;

	public MonthEndSummaryScheduler(MonthlySummaryService monthlySummaryService, Clock clock) {
		this.monthlySummaryService = monthlySummaryService;
		this.clock = clock;
	}

	@Scheduled(cron = "${finance.summary.close-cron:0 5 0 * * *}", zone = "Europe/Istanbul")
	public void closePreviousMonth() {
		monthlySummaryService.closeMonthForAllUsers(YearMonth.now(clock).minusMonths(1));
	}

}
