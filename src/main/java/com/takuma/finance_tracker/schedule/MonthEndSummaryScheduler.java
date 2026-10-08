package com.takuma.finance_tracker.schedule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.service.MonthlySummaryService;

@Component
@ConditionalOnProperty(name = "spring.task.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class MonthEndSummaryScheduler {

	private final MonthlySummaryService monthlySummaryService;
	private final Clock clock;

	public MonthEndSummaryScheduler(MonthlySummaryService monthlySummaryService, Clock clock) {
		this.monthlySummaryService = monthlySummaryService;
		this.clock = clock;
	}

	@Scheduled(cron = "${finance.summary.month-end-cron:0 0 20 L * *}")
	public void sendMonthEndSummaries() {
		LocalDate today = LocalDate.now(clock);
		if (today.getDayOfMonth() != today.lengthOfMonth()) {
			return;
		}
		monthlySummaryService.closeMonthForAllUsers(YearMonth.from(today));
	}

}
