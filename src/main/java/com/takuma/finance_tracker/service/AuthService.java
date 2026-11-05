package com.takuma.finance_tracker.service;

import com.takuma.finance_tracker.dto.AuthTokenResponse;
import com.takuma.finance_tracker.dto.ChangePasswordRequest;
import com.takuma.finance_tracker.dto.LoginRequest;
import com.takuma.finance_tracker.dto.RegisterRequest;

public interface AuthService {

	AuthTokenResponse register(RegisterRequest request);

	AuthTokenResponse login(LoginRequest request);

	void sendPasswordCode();

	AuthTokenResponse changePassword(ChangePasswordRequest request);

}
