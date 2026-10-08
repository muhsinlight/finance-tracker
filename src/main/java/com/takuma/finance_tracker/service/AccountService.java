package com.takuma.finance_tracker.service;

import java.util.List;

import com.takuma.finance_tracker.dto.AccountResponse;
import com.takuma.finance_tracker.dto.CreateAccountRequest;
import com.takuma.finance_tracker.dto.UpdateAccountRequest;

public interface AccountService {

	AccountResponse create(CreateAccountRequest request);

	List<AccountResponse> list();

	AccountResponse getById(Long id);

	AccountResponse update(Long id, UpdateAccountRequest request);

	void delete(Long id);

}
