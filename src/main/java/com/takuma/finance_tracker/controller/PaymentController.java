package com.takuma.finance_tracker.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.CreatePaymentRequest;
import com.takuma.finance_tracker.dto.PageResponse;
import com.takuma.finance_tracker.dto.PaymentResponse;
import com.takuma.finance_tracker.dto.UpdatePaymentRequest;
import com.takuma.finance_tracker.service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<PaymentResponse>> create(@Valid @RequestBody CreatePaymentRequest request) {
		return ApiResponse.<PaymentResponse>builder()
				.status(HttpStatus.CREATED)
				.message("Payment created")
				.data(paymentService.create(request))
				.response();
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> list(
			@RequestParam(required = false) Long accountId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Boolean withPayUrl,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ApiResponse.<PageResponse<PaymentResponse>>builder()
				.data(paymentService.list(accountId, from, to, withPayUrl, page, size))
				.response();
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<PaymentResponse>> update(@PathVariable Long id,
			@Valid @RequestBody UpdatePaymentRequest request) {
		return ApiResponse.<PaymentResponse>builder()
				.message("Payment updated")
				.data(paymentService.update(id, request))
				.response();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<String>> delete(@PathVariable Long id) {
		paymentService.delete(id);
		return ApiResponse.<String>builder()
				.message("Payment deleted")
				.data("Payment removed")
				.response();
	}

}
