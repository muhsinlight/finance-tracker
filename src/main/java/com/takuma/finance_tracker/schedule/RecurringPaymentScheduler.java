package com.takuma.finance_tracker.schedule;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.service.RecurringPaymentService;

@Component
@ConditionalOnProperty(name = "finance.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class RecurringPaymentScheduler {

	private final RecurringPaymentService recurringPaymentService;

	public RecurringPaymentScheduler(RecurringPaymentService recurringPaymentService) {
		this.recurringPaymentService = recurringPaymentService;
	}

	@Scheduled(cron = "${finance.recurring.cron:0 0 6 * * *}", zone = "Europe/Istanbul")
	public void applyRecurringPayments() {
		recurringPaymentService.applyDue();
	}

}
