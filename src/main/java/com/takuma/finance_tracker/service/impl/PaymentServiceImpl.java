package com.takuma.finance_tracker.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.core.Money;
import com.takuma.finance_tracker.core.PayUrl;
import com.takuma.finance_tracker.dataaccess.AccountRepository;
import com.takuma.finance_tracker.dataaccess.CategoryRepository;
import com.takuma.finance_tracker.dataaccess.PaymentRepository;
import com.takuma.finance_tracker.dto.CreatePaymentRequest;
import com.takuma.finance_tracker.dto.PageResponse;
import com.takuma.finance_tracker.dto.PaymentResponse;
import com.takuma.finance_tracker.dto.UpdatePaymentRequest;
import com.takuma.finance_tracker.dto.mapper.PaymentMapper;
import com.takuma.finance_tracker.entity.Category;
import com.takuma.finance_tracker.entity.Payment;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.exception.NotFoundException;
import com.takuma.finance_tracker.service.PaymentService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;

@Service
public class PaymentServiceImpl implements PaymentService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final int DEFAULT_PAGE_SIZE = 20;
	private static final LocalDate OPEN_START = LocalDate.of(1, 1, 1);
	private static final LocalDate OPEN_END = LocalDate.of(9999, 12, 31);

	private final PaymentRepository paymentRepository;
	private final AccountRepository accountRepository;
	private final CategoryRepository categoryRepository;
	private final PaymentMapper paymentMapper;
	private final Clock clock;
	private final CurrentUserProvider currentUserProvider;

	public PaymentServiceImpl(PaymentRepository paymentRepository, AccountRepository accountRepository,
			CategoryRepository categoryRepository, PaymentMapper paymentMapper, Clock clock,
			CurrentUserProvider currentUserProvider) {
		this.paymentRepository = paymentRepository;
		this.accountRepository = accountRepository;
		this.categoryRepository = categoryRepository;
		this.paymentMapper = paymentMapper;
		this.clock = clock;
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	@Transactional
	public PaymentResponse create(CreatePaymentRequest request) {
		Long userId = currentUserProvider.userId();
		Category category = loadCategory(userId, request.categoryId(), request.direction());
		ensureAccountOwned(userId, request.accountId());
		String payUrl = resolvePayUrl(request.payUrl(), category);
		Payment payment = Payment.create(userId, request.accountId(), request.categoryId(),
				Money.of(request.amount()), request.direction(), request.occurredOn(), request.description(), payUrl,
				clock.instant());
		return paymentMapper.toResponse(paymentRepository.save(payment));
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<PaymentResponse> list(Long accountId, LocalDate from, LocalDate to, Boolean withPayUrl,
			int page, int size) {
		Long userId = currentUserProvider.userId();
		if (from != null && to != null && from.isAfter(to)) {
			throw new InvalidRequestException();
		}
		if (accountId != null) {
			ensureAccountOwned(userId, accountId);
		}
		PageRequest pageable = PageRequest.of(Math.max(page, 0), normalizePageSize(size));
		LocalDate fromDate = from == null ? OPEN_START : from;
		LocalDate toDate = to == null ? OPEN_END : to;
		boolean allAccounts = accountId == null;
		long accountFilter = 0L;
		if (accountId != null) {
			accountFilter = accountId.longValue();
		}
		Page<Payment> payments = paymentRepository.findPage(userId, accountFilter, allAccounts, fromDate, toDate,
				Boolean.TRUE.equals(withPayUrl), pageable);
		List<PaymentResponse> items = new ArrayList<>();
		for (Payment payment : payments.getContent()) {
			items.add(paymentMapper.toResponse(payment));
		}
		return new PageResponse<>(items, payments.getNumber(), payments.getSize(), payments.getTotalElements(),
				payments.getTotalPages());
	}

	@Override
	@Transactional
	public PaymentResponse update(Long id, UpdatePaymentRequest request) {
		Long userId = currentUserProvider.userId();
		Payment payment = paymentRepository.findByIdAndUserId(id, userId).orElseThrow(NotFoundException::new);
		Category category = loadCategory(userId, request.categoryId(), request.direction());
		ensureAccountOwned(userId, request.accountId());
		String payUrl = resolvePayUrl(request.payUrl(), category);
		payment.replaceDetails(request.accountId(), request.categoryId(), Money.of(request.amount()),
				request.direction(), request.occurredOn(), request.description(), payUrl);
		return paymentMapper.toResponse(payment);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Long userId = currentUserProvider.userId();
		Payment payment = paymentRepository.findByIdAndUserId(id, userId).orElseThrow(NotFoundException::new);
		paymentRepository.delete(payment);
	}

	private Category loadCategory(Long userId, Long categoryId, CategoryKind direction) {
		Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
				.orElseThrow(NotFoundException::new);
		if (category.getKind() != direction) {
			throw new InvalidRequestException();
		}
		return category;
	}

	private String resolvePayUrl(String requestPayUrl, Category category) {
		if (requestPayUrl != null && !requestPayUrl.isBlank()) {
			return PayUrl.normalize(requestPayUrl);
		}
		return category.getPayUrl();
	}

	private void ensureAccountOwned(Long userId, Long accountId) {
		accountRepository.findByIdAndUserId(accountId, userId).orElseThrow(NotFoundException::new);
	}

	private int normalizePageSize(int size) {
		if (size < 1) {
			return DEFAULT_PAGE_SIZE;
		}
		return Math.min(size, MAX_PAGE_SIZE);
	}

}
