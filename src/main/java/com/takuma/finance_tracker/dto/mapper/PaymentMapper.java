package com.takuma.finance_tracker.dto.mapper;

import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.dto.PaymentResponse;
import com.takuma.finance_tracker.entity.Payment;

@Component
public class PaymentMapper {

	public PaymentResponse toResponse(Payment payment) {
		return new PaymentResponse(payment.getId(), payment.getAccountId(), payment.getCategoryId(),
				payment.getAmount(), payment.getDirection(), payment.getOccurredOn(), payment.getDescription(),
				payment.getPayUrl());
	}

}
