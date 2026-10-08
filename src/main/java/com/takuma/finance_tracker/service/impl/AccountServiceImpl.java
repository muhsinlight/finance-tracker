package com.takuma.finance_tracker.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.dataaccess.AccountBalance;
import com.takuma.finance_tracker.dataaccess.AccountRepository;
import com.takuma.finance_tracker.dataaccess.PaymentRepository;
import com.takuma.finance_tracker.dataaccess.RecurringPaymentRepository;
import com.takuma.finance_tracker.dto.AccountResponse;
import com.takuma.finance_tracker.dto.CreateAccountRequest;
import com.takuma.finance_tracker.dto.UpdateAccountRequest;
import com.takuma.finance_tracker.dto.mapper.AccountMapper;
import com.takuma.finance_tracker.entity.Account;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.exception.NotFoundException;
import com.takuma.finance_tracker.service.AccountService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;

@Service
public class AccountServiceImpl implements AccountService {

	private final AccountRepository accountRepository;
	private final PaymentRepository paymentRepository;
	private final RecurringPaymentRepository recurringPaymentRepository;
	private final AccountMapper accountMapper;
	private final Clock clock;
	private final CurrentUserProvider currentUserProvider;

	public AccountServiceImpl(AccountRepository accountRepository, PaymentRepository paymentRepository,
			RecurringPaymentRepository recurringPaymentRepository, AccountMapper accountMapper, Clock clock,
			CurrentUserProvider currentUserProvider) {
		this.accountRepository = accountRepository;
		this.paymentRepository = paymentRepository;
		this.recurringPaymentRepository = recurringPaymentRepository;
		this.accountMapper = accountMapper;
		this.clock = clock;
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	@Transactional
	public AccountResponse create(CreateAccountRequest request) {
		Account account = Account.create(currentUserProvider.userId(), request.name(), request.type(),
				request.openingBalance(), clock.instant());
		return accountMapper.toResponse(accountRepository.save(account), BigDecimal.ZERO);
	}

	@Override
	@Transactional(readOnly = true)
	public List<AccountResponse> list() {
		Long userId = currentUserProvider.userId();
		Map<Long, BigDecimal> balances = balancesByAccountId(userId);
		List<AccountResponse> responses = new ArrayList<>();
		for (Account account : accountRepository.findByUserIdOrderByIdAsc(userId)) {
			BigDecimal balance = balances.getOrDefault(account.getId(), BigDecimal.ZERO);
			responses.add(accountMapper.toResponse(account, balance));
		}
		return responses;
	}

	@Override
	@Transactional(readOnly = true)
	public AccountResponse getById(Long id) {
		Long userId = currentUserProvider.userId();
		Account account = accountRepository.findByIdAndUserId(id, userId)
				.orElseThrow(NotFoundException::new);
		BigDecimal balance = paymentRepository.sumBalanceByUserIdAndAccountId(userId, id, CategoryKind.INCOME);
		return accountMapper.toResponse(account, balance);
	}

	@Override
	@Transactional
	public AccountResponse update(Long id, UpdateAccountRequest request) {
		Long userId = currentUserProvider.userId();
		Account account = accountRepository.findByIdAndUserId(id, userId).orElseThrow(NotFoundException::new);
		account.replace(request.name(), request.type(), request.openingBalance());
		BigDecimal balance = paymentRepository.sumBalanceByUserIdAndAccountId(userId, id, CategoryKind.INCOME);
		return accountMapper.toResponse(account, balance);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Long userId = currentUserProvider.userId();
		Account account = accountRepository.findByIdAndUserId(id, userId).orElseThrow(NotFoundException::new);
		if (paymentRepository.existsByUserIdAndAccountId(userId, id)
				|| recurringPaymentRepository.existsByUserIdAndAccountId(userId, id)) {
			throw new InvalidRequestException();
		}
		accountRepository.delete(account);
	}

	private Map<Long, BigDecimal> balancesByAccountId(Long userId) {
		Map<Long, BigDecimal> balances = new HashMap<>();
		for (AccountBalance row : paymentRepository.sumBalancesByUserId(userId, CategoryKind.INCOME)) {
			balances.put(row.accountId(), row.balance());
		}
		return balances;
	}

}
