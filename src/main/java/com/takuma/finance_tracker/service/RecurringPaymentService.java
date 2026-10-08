package com.takuma.finance_tracker.service;

import java.util.List;

import com.takuma.finance_tracker.dto.CreateRecurringPaymentRequest;
import com.takuma.finance_tracker.dto.RecurringPaymentResponse;
import com.takuma.finance_tracker.dto.UpdateRecurringPaymentRequest;

public interface RecurringPaymentService {

	RecurringPaymentResponse create(CreateRecurringPaymentRequest request);

	List<RecurringPaymentResponse> list();

	RecurringPaymentResponse update(Long id, UpdateRecurringPaymentRequest request);

	void delete(Long id);

	void applyDue();

}
