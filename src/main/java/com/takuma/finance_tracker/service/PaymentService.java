package com.takuma.finance_tracker.service;

import java.time.LocalDate;

import com.takuma.finance_tracker.dto.CreatePaymentRequest;
import com.takuma.finance_tracker.dto.PageResponse;
import com.takuma.finance_tracker.dto.PaymentResponse;
import com.takuma.finance_tracker.dto.UpdatePaymentRequest;

public interface PaymentService {

	PaymentResponse create(CreatePaymentRequest request);

	PageResponse<PaymentResponse> list(Long accountId, LocalDate from, LocalDate to, Boolean withPayUrl, int page,
			int size);

	PaymentResponse update(Long id, UpdatePaymentRequest request);

	void delete(Long id);

}
