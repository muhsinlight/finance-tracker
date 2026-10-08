package com.takuma.finance_tracker.schedule;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.service.RecurringPaymentService;

@Component
@ConditionalOnProperty(name = "spring.task.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class RecurringPaymentScheduler {

	private final RecurringPaymentService recurringPaymentService;

	public RecurringPaymentScheduler(RecurringPaymentService recurringPaymentService) {
		this.recurringPaymentService = recurringPaymentService;
	}

	@Scheduled(cron = "${finance.recurring.cron:0 0 6 * * *}")
	public void applyRecurringPayments() {
		recurringPaymentService.applyDue();
	}

}
