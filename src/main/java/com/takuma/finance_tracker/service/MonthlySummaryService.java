package com.takuma.finance_tracker.service;

import java.time.YearMonth;
import java.util.List;

import com.takuma.finance_tracker.dto.MonthlySummaryResponse;

public interface MonthlySummaryService {

	List<MonthlySummaryResponse> list();

	MonthlySummaryResponse current();

	MonthlySummaryResponse get(int year, int month);

	void closeMonthForAllUsers(YearMonth month);

}
