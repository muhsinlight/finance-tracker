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

import com.takuma.finance_tracker.dto.AccountResponse;
import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.CreateAccountRequest;
import com.takuma.finance_tracker.dto.UpdateAccountRequest;
import com.takuma.finance_tracker.service.AccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

	private final AccountService accountService;

	public AccountController(AccountService accountService) {
		this.accountService = accountService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<AccountResponse>> create(@Valid @RequestBody CreateAccountRequest request) {
		return ApiResponse.<AccountResponse>builder()
				.status(HttpStatus.CREATED)
				.message("Account created")
				.data(accountService.create(request))
				.response();
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<AccountResponse>>> list() {
		return ApiResponse.<List<AccountResponse>>builder()
				.data(accountService.list())
				.response();
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<AccountResponse>> getById(@PathVariable Long id) {
		return ApiResponse.<AccountResponse>builder()
				.data(accountService.getById(id))
				.response();
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<AccountResponse>> update(@PathVariable Long id,
			@Valid @RequestBody UpdateAccountRequest request) {
		return ApiResponse.<AccountResponse>builder()
				.message("Account updated")
				.data(accountService.update(id, request))
				.response();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<String>> delete(@PathVariable Long id) {
		accountService.delete(id);
		return ApiResponse.<String>builder()
				.message("Account deleted")
				.data("Account removed")
				.response();
	}

}
