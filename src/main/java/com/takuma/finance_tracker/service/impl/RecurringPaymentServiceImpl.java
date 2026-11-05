package com.takuma.finance_tracker.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.core.Money;
import com.takuma.finance_tracker.core.PayUrl;
import com.takuma.finance_tracker.dataaccess.AccountRepository;
import com.takuma.finance_tracker.dataaccess.CategoryRepository;
import com.takuma.finance_tracker.dataaccess.PaymentRepository;
import com.takuma.finance_tracker.dataaccess.RecurringPaymentRepository;
import com.takuma.finance_tracker.dto.CreateRecurringPaymentRequest;
import com.takuma.finance_tracker.dto.RecurringPaymentResponse;
import com.takuma.finance_tracker.dto.UpdateRecurringPaymentRequest;
import com.takuma.finance_tracker.dto.mapper.RecurringPaymentMapper;
import com.takuma.finance_tracker.entity.Category;
import com.takuma.finance_tracker.entity.Payment;
import com.takuma.finance_tracker.entity.RecurringPayment;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.exception.NotFoundException;
import com.takuma.finance_tracker.service.RecurringPaymentService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;

@Service
public class RecurringPaymentServiceImpl implements RecurringPaymentService {

	private static final Logger log = LoggerFactory.getLogger(RecurringPaymentServiceImpl.class);

	private final RecurringPaymentRepository recurringPaymentRepository;
	private final PaymentRepository paymentRepository;
	private final AccountRepository accountRepository;
	private final CategoryRepository categoryRepository;
	private final RecurringPaymentMapper recurringPaymentMapper;
	private final Clock clock;
	private final CurrentUserProvider currentUserProvider;
	private final TransactionTemplate transactionTemplate;

	public RecurringPaymentServiceImpl(RecurringPaymentRepository recurringPaymentRepository,
			PaymentRepository paymentRepository, AccountRepository accountRepository,
			CategoryRepository categoryRepository, RecurringPaymentMapper recurringPaymentMapper, Clock clock,
			CurrentUserProvider currentUserProvider, PlatformTransactionManager transactionManager) {
		this.recurringPaymentRepository = recurringPaymentRepository;
		this.paymentRepository = paymentRepository;
		this.accountRepository = accountRepository;
		this.categoryRepository = categoryRepository;
		this.recurringPaymentMapper = recurringPaymentMapper;
		this.clock = clock;
		this.currentUserProvider = currentUserProvider;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
		this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@Override
	@Transactional
	public RecurringPaymentResponse create(CreateRecurringPaymentRequest request) {
		Long userId = currentUserProvider.userId();
		Category category = loadCategory(userId, request.categoryId(), request.direction());
		ensureAccountOwned(userId, request.accountId());
		RecurringPayment saved = recurringPaymentRepository.save(RecurringPayment.create(userId, request.accountId(),
				request.categoryId(), Money.of(request.amount()), request.direction(), request.dayOfMonth(),
				request.description(), resolvePayUrl(request.payUrl(), category), clock.instant()));
		LocalDate today = LocalDate.now(clock);
		YearMonth month = YearMonth.from(today);
		int dueDay = Math.min(saved.getDayOfMonth(), month.lengthOfMonth());
		if (today.getDayOfMonth() > dueDay) {
			// Due day already passed: the first payment is next month.
			saved.markApplied(month.getYear(), month.getMonthValue());
		}
		else {
			applyOne(saved, today);
		}
		return recurringPaymentMapper.toResponse(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public List<RecurringPaymentResponse> list() {
		List<RecurringPaymentResponse> responses = new ArrayList<>();
		for (RecurringPayment payment : recurringPaymentRepository
				.findByUserIdOrderByIdAsc(currentUserProvider.userId())) {
			responses.add(recurringPaymentMapper.toResponse(payment));
		}
		return responses;
	}

	@Override
	@Transactional
	public RecurringPaymentResponse update(Long id, UpdateRecurringPaymentRequest request) {
		Long userId = currentUserProvider.userId();
		RecurringPayment payment = recurringPaymentRepository.findByIdAndUserId(id, userId)
				.orElseThrow(NotFoundException::new);
		Category category = loadCategory(userId, request.categoryId(), request.direction());
		ensureAccountOwned(userId, request.accountId());
		payment.replace(request.accountId(), request.categoryId(), Money.of(request.amount()), request.direction(),
				request.dayOfMonth(), request.description(), resolvePayUrl(request.payUrl(), category),
				request.active());
		applyOne(payment, LocalDate.now(clock));
		return recurringPaymentMapper.toResponse(payment);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		RecurringPayment payment = recurringPaymentRepository.findByIdAndUserId(id, currentUserProvider.userId())
				.orElseThrow(NotFoundException::new);
		recurringPaymentRepository.delete(payment);
	}

	@Override
	public void applyDue() {
		LocalDate today = LocalDate.now(clock);
		List<Long> ids = new ArrayList<>();
		for (RecurringPayment payment : recurringPaymentRepository.findByActiveTrueOrderByIdAsc()) {
			ids.add(payment.getId());
		}
		for (Long id : ids) {
			try {
				transactionTemplate.executeWithoutResult(status -> applyLocked(id, today));
			}
			catch (RuntimeException exception) {
				log.warn("Recurring payment {} was not applied", id, exception);
			}
		}
	}

	private void applyLocked(Long id, LocalDate today) {
		RecurringPayment payment = recurringPaymentRepository.findLockedById(id).orElse(null);
		if (payment == null) {
			return;
		}
		applyOne(payment, today);
	}

	private void applyOne(RecurringPayment payment, LocalDate today) {
		if (!payment.isActive()) {
			return;
		}
		YearMonth month = YearMonth.from(today);
		if (payment.alreadyApplied(month.getYear(), month.getMonthValue())) {
			return;
		}
		int dueDay = Math.min(payment.getDayOfMonth(), month.lengthOfMonth());
		if (today.getDayOfMonth() < dueDay) {
			return;
		}
		paymentRepository.save(Payment.createFromRecurring(payment.getId(), month.getYear(), month.getMonthValue(),
				payment.getUserId(), payment.getAccountId(), payment.getCategoryId(), Money.of(payment.getAmount()),
				payment.getDirection(), month.atDay(dueDay), payment.getDescription(), payment.getPayUrl(),
				clock.instant()));
		payment.markApplied(month.getYear(), month.getMonthValue());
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

}
