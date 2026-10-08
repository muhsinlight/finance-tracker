package com.takuma.finance_tracker.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.CreateRecurringPaymentRequest;
import com.takuma.finance_tracker.dto.RecurringPaymentResponse;
import com.takuma.finance_tracker.dto.UpdateRecurringPaymentRequest;
import com.takuma.finance_tracker.service.RecurringPaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments/recurring")
public class RecurringPaymentController {

	private final RecurringPaymentService recurringPaymentService;

	public RecurringPaymentController(RecurringPaymentService recurringPaymentService) {
		this.recurringPaymentService = recurringPaymentService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<RecurringPaymentResponse>> create(
			@Valid @RequestBody CreateRecurringPaymentRequest request) {
		return ApiResponse.<RecurringPaymentResponse>builder()
				.status(HttpStatus.CREATED)
				.message("Recurring payment created")
				.data(recurringPaymentService.create(request))
				.response();
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<RecurringPaymentResponse>>> list() {
		return ApiResponse.<List<RecurringPaymentResponse>>builder()
				.data(recurringPaymentService.list())
				.response();
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<RecurringPaymentResponse>> update(@PathVariable Long id,
			@Valid @RequestBody UpdateRecurringPaymentRequest request) {
		return ApiResponse.<RecurringPaymentResponse>builder()
				.message("Recurring payment updated")
				.data(recurringPaymentService.update(id, request))
				.response();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<String>> delete(@PathVariable Long id) {
		recurringPaymentService.delete(id);
		return ApiResponse.<String>builder()
				.message("Recurring payment deleted")
				.data("Recurring payment removed")
				.response();
	}

}
