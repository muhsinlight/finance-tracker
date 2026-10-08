package com.takuma.finance_tracker.service;

import com.takuma.finance_tracker.dto.UsdRateResponse;

public interface ExchangeRateService {

	UsdRateResponse current();

}
