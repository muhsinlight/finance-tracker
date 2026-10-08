package com.takuma.finance_tracker.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;
import com.takuma.finance_tracker.service.MonthlySummaryService;

@RestController
@RequestMapping("/api/monthly-summaries")
public class MonthlySummaryController {

	private final MonthlySummaryService monthlySummaryService;

	public MonthlySummaryController(MonthlySummaryService monthlySummaryService) {
		this.monthlySummaryService = monthlySummaryService;
	}

	@GetMapping("/current")
	public ResponseEntity<ApiResponse<MonthlySummaryResponse>> current() {
		return ApiResponse.<MonthlySummaryResponse>builder()
				.data(monthlySummaryService.current())
				.response();
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<MonthlySummaryResponse>>> list() {
		return ApiResponse.<List<MonthlySummaryResponse>>builder()
				.data(monthlySummaryService.list())
				.response();
	}

	@GetMapping("/{year}/{month}")
	public ResponseEntity<ApiResponse<MonthlySummaryResponse>> get(@PathVariable int year, @PathVariable int month) {
		return ApiResponse.<MonthlySummaryResponse>builder()
				.data(monthlySummaryService.get(year, month))
				.response();
	}

}
