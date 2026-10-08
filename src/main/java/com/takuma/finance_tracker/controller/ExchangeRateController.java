package com.takuma.finance_tracker.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.UsdRateResponse;
import com.takuma.finance_tracker.service.ExchangeRateService;

@RestController
@RequestMapping("/api/exchange-rates")
public class ExchangeRateController {

	private final ExchangeRateService exchangeRateService;

	public ExchangeRateController(ExchangeRateService exchangeRateService) {
		this.exchangeRateService = exchangeRateService;
	}

	@GetMapping("/usd")
	public ResponseEntity<ApiResponse<UsdRateResponse>> usd() {
		return ApiResponse.<UsdRateResponse>builder()
				.data(exchangeRateService.current())
				.response();
	}

}
