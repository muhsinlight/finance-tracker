package com.takuma.finance_tracker.dto.mapper;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.core.Money;
import com.takuma.finance_tracker.dto.AccountResponse;
import com.takuma.finance_tracker.entity.Account;

@Component
public class AccountMapper {

	public AccountResponse toResponse(Account account, BigDecimal movement) {
		BigDecimal flow = movement == null ? BigDecimal.ZERO : movement;
		BigDecimal opening = account.getOpeningBalance();
		if (opening == null) {
			opening = BigDecimal.ZERO;
		}
		return new AccountResponse(account.getId(), account.getName(), account.getType(), account.getCurrency(),
				Money.scale(opening), Money.scale(opening.add(flow)));
	}

}
