package com.takuma.finance_tracker.dto.mapper;

import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.dto.RecurringPaymentResponse;
import com.takuma.finance_tracker.entity.RecurringPayment;

@Component
public class RecurringPaymentMapper {

	public RecurringPaymentResponse toResponse(RecurringPayment payment) {
		return new RecurringPaymentResponse(payment.getId(), payment.getAccountId(), payment.getCategoryId(),
				payment.getAmount(), payment.getDirection(), payment.getDayOfMonth(), payment.getDescription(),
				payment.getPayUrl(), payment.isActive(), payment.getLastAppliedYear(), payment.getLastAppliedMonth());
	}

}
