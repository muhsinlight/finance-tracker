package com.takuma.finance_tracker.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.AuthTokenResponse;
import com.takuma.finance_tracker.dto.ChangePasswordRequest;
import com.takuma.finance_tracker.dto.LoginRequest;
import com.takuma.finance_tracker.dto.RegisterRequest;
import com.takuma.finance_tracker.service.AuthService;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	@SecurityRequirements
	public ResponseEntity<ApiResponse<AuthTokenResponse>> register(@Valid @RequestBody RegisterRequest request) {
		return ApiResponse.<AuthTokenResponse>builder()
				.status(HttpStatus.CREATED)
				.message("User registered")
				.data(authService.register(request))
				.response();
	}

	@PostMapping("/login")
	@SecurityRequirements
	public ResponseEntity<ApiResponse<AuthTokenResponse>> login(@Valid @RequestBody LoginRequest request) {
		return ApiResponse.<AuthTokenResponse>builder()
				.message("Logged in")
				.data(authService.login(request))
				.response();
	}

	@PostMapping("/logout")
	@SecurityRequirements
	public ResponseEntity<ApiResponse<String>> logout() {
		return ApiResponse.<String>builder()
				.message("Logged out")
				.data("Remove the access token on the client")
				.response();
	}

	@PostMapping("/password/code")
	public ResponseEntity<ApiResponse<String>> sendPasswordCode() {
		authService.sendPasswordCode();
		return ApiResponse.<String>builder()
				.message("Password code sent")
				.data("Check your email")
				.response();
	}

	@PostMapping("/password")
	public ResponseEntity<ApiResponse<AuthTokenResponse>> changePassword(
			@Valid @RequestBody ChangePasswordRequest request) {
		return ApiResponse.<AuthTokenResponse>builder()
				.message("Password changed")
				.data(authService.changePassword(request))
				.response();
	}

}
