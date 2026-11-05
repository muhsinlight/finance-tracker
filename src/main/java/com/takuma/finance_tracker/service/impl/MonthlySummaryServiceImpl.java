package com.takuma.finance_tracker.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.core.Money;
import com.takuma.finance_tracker.dataaccess.CategoryRepository;
import com.takuma.finance_tracker.dataaccess.CategoryTotal;
import com.takuma.finance_tracker.dataaccess.MonthlySummaryLineRepository;
import com.takuma.finance_tracker.dataaccess.MonthlySummaryRepository;
import com.takuma.finance_tracker.dataaccess.PaymentRepository;
import com.takuma.finance_tracker.dataaccess.UserRepository;
import com.takuma.finance_tracker.dto.MonthlySummaryLineResponse;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;
import com.takuma.finance_tracker.dto.mapper.MonthlySummaryMapper;
import com.takuma.finance_tracker.entity.Category;
import com.takuma.finance_tracker.entity.MonthlySummary;
import com.takuma.finance_tracker.entity.MonthlySummaryLine;
import com.takuma.finance_tracker.entity.User;
import com.takuma.finance_tracker.exception.NotFoundException;
import com.takuma.finance_tracker.mail.MonthlySummaryMailSender;
import com.takuma.finance_tracker.service.MonthlySummaryService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;

@Service
public class MonthlySummaryServiceImpl implements MonthlySummaryService {

	private static final Logger log = LoggerFactory.getLogger(MonthlySummaryServiceImpl.class);

	private final MonthlySummaryRepository monthlySummaryRepository;
	private final MonthlySummaryLineRepository monthlySummaryLineRepository;
	private final PaymentRepository paymentRepository;
	private final CategoryRepository categoryRepository;
	private final UserRepository userRepository;
	private final MonthlySummaryMapper monthlySummaryMapper;
	private final MonthlySummaryMailSender mailSender;
	private final Clock clock;
	private final CurrentUserProvider currentUserProvider;
	private final TransactionTemplate transactionTemplate;

	public MonthlySummaryServiceImpl(MonthlySummaryRepository monthlySummaryRepository,
			MonthlySummaryLineRepository monthlySummaryLineRepository, PaymentRepository paymentRepository,
			CategoryRepository categoryRepository, UserRepository userRepository,
			MonthlySummaryMapper monthlySummaryMapper, MonthlySummaryMailSender mailSender, Clock clock,
			CurrentUserProvider currentUserProvider, PlatformTransactionManager transactionManager) {
		this.monthlySummaryRepository = monthlySummaryRepository;
		this.monthlySummaryLineRepository = monthlySummaryLineRepository;
		this.paymentRepository = paymentRepository;
		this.categoryRepository = categoryRepository;
		this.userRepository = userRepository;
		this.monthlySummaryMapper = monthlySummaryMapper;
		this.mailSender = mailSender;
		this.clock = clock;
		this.currentUserProvider = currentUserProvider;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MonthlySummaryResponse> list() {
		Long userId = currentUserProvider.userId();
		List<MonthlySummary> summaries = monthlySummaryRepository
				.findByUserIdOrderBySummaryYearDescSummaryMonthDesc(userId);
		List<MonthlySummaryResponse> responses = new ArrayList<>();
		if (summaries.isEmpty()) {
			return responses;
		}
		List<Long> summaryIds = new ArrayList<>();
		for (MonthlySummary summary : summaries) {
			summaryIds.add(summary.getId());
		}
		Map<Long, List<MonthlySummaryLine>> linesBySummaryId = new HashMap<>();
		for (MonthlySummaryLine line : monthlySummaryLineRepository
				.findByMonthlySummaryIdInOrderByKindAscCategoryNameAsc(summaryIds)) {
			linesBySummaryId.computeIfAbsent(line.getMonthlySummaryId(), id -> new ArrayList<>()).add(line);
		}
		for (MonthlySummary summary : summaries) {
			responses.add(monthlySummaryMapper.toResponse(summary,
					linesBySummaryId.getOrDefault(summary.getId(), List.of())));
		}
		return responses;
	}

	@Override
	@Transactional(readOnly = true)
	public MonthlySummaryResponse current() {
		Long userId = currentUserProvider.userId();
		YearMonth month = YearMonth.from(LocalDate.now(clock));
		List<CategoryTotal> rows = paymentRepository.sumByCategoryAndDirection(userId, month.atDay(1),
				month.atEndOfMonth());
		Totals totals = computeTotals(rows);
		return monthlySummaryMapper.toCurrent(month.getYear(), month.getMonthValue(), totals.totalIncome(),
				totals.totalExpense(), totals.net(), linesFor(userId, rows));
	}

	@Override
	@Transactional(readOnly = true)
	public MonthlySummaryResponse get(int year, int month) {
		Long userId = currentUserProvider.userId();
		MonthlySummary summary = monthlySummaryRepository.findByUserIdAndSummaryYearAndSummaryMonth(userId, year, month)
				.orElseThrow(NotFoundException::new);
		return toResponseWithLines(summary);
	}

	@Override
	public void closeMonthForAllUsers(YearMonth month) {
		for (User user : userRepository.findAll()) {
			try {
				MonthlySummary summary = transactionTemplate.execute(status -> loadOrSave(user.getId(), month));
				if (summary == null) {
					continue;
				}
				trySend(user, summary);
			}
			catch (RuntimeException exception) {
				log.warn("Monthly summary {} was not closed for user {}", month, user.getId(), exception);
			}
		}
	}

	private MonthlySummary loadOrSave(Long userId, YearMonth month) {
		Optional<MonthlySummary> existing = monthlySummaryRepository
				.findByUserIdAndSummaryYearAndSummaryMonth(userId, month.getYear(), month.getMonthValue());
		if (existing.isPresent()) {
			return existing.get();
		}
		LocalDate from = month.atDay(1);
		LocalDate to = month.atEndOfMonth();
		List<CategoryTotal> rows = paymentRepository.sumByCategoryAndDirection(userId, from, to);
		Totals totals = computeTotals(rows);
		MonthlySummary summary = monthlySummaryRepository.save(MonthlySummary.create(userId, month.getYear(),
				month.getMonthValue(), totals.totalIncome(), totals.totalExpense(), totals.net(), clock.instant()));
		saveLines(userId, summary.getId(), rows);
		return summary;
	}

	private void trySend(User user, MonthlySummary summary) {
		if (!mailSender.isEnabled()) {
			return;
		}
		MonthlySummaryResponse mailBody = toResponseWithLines(summary);
		boolean claimed = Boolean.TRUE.equals(transactionTemplate.execute(status -> claimEmailSend(summary.getId())));
		if (!claimed) {
			return;
		}
		try {
			mailSender.send(user.getEmail(), mailBody);
		}
		catch (RuntimeException exception) {
			log.warn("Monthly summary mail failed for user {}", user.getId(), exception);
			transactionTemplate.executeWithoutResult(status -> clearEmailed(summary.getId()));
		}
	}

	private boolean claimEmailSend(Long summaryId) {
		MonthlySummary locked = monthlySummaryRepository.findLockedById(summaryId).orElseThrow(NotFoundException::new);
		if (locked.getEmailedAt() != null) {
			return false;
		}
		locked.markEmailed(clock.instant());
		return true;
	}

	private void clearEmailed(Long summaryId) {
		MonthlySummary current = monthlySummaryRepository.findById(summaryId).orElseThrow(NotFoundException::new);
		current.markEmailed(null);
	}

	private void saveLines(Long userId, Long summaryId, List<CategoryTotal> rows) {
		Map<Long, Category> categories = categoriesById(userId);
		for (CategoryTotal row : rows) {
			Category category = categories.get(row.categoryId());
			String categoryName = category != null ? category.getName() : "Unknown";
			monthlySummaryLineRepository.save(MonthlySummaryLine.create(summaryId, row.categoryId(), categoryName,
					row.direction(), Money.scale(row.total())));
		}
	}

	private Totals computeTotals(List<CategoryTotal> rows) {
		BigDecimal income = BigDecimal.ZERO;
		BigDecimal expense = BigDecimal.ZERO;
		for (CategoryTotal row : rows) {
			BigDecimal amount = Money.scale(row.total());
			if (row.direction() == CategoryKind.INCOME) {
				income = income.add(amount);
			}
			else {
				expense = expense.add(amount);
			}
		}
		return new Totals(Money.scale(income), Money.scale(expense), Money.scale(income.subtract(expense)));
	}

	private List<MonthlySummaryLineResponse> linesFor(Long userId, List<CategoryTotal> rows) {
		Map<Long, Category> categories = categoriesById(userId);
		List<MonthlySummaryLineResponse> lines = new ArrayList<>();
		for (CategoryTotal row : rows) {
			Category category = categories.get(row.categoryId());
			String categoryName = category != null ? category.getName() : "Unknown";
			lines.add(monthlySummaryMapper.toLine(row.categoryId(), categoryName, row.direction(),
					Money.scale(row.total())));
		}
		return lines;
	}

	private Map<Long, Category> categoriesById(Long userId) {
		Map<Long, Category> map = new HashMap<>();
		for (Category category : categoryRepository.findByUserIdOrderByIdAsc(userId)) {
			map.put(category.getId(), category);
		}
		return map;
	}

	private MonthlySummaryResponse toResponseWithLines(MonthlySummary summary) {
		List<MonthlySummaryLine> lines = monthlySummaryLineRepository
				.findByMonthlySummaryIdOrderByKindAscCategoryNameAsc(summary.getId());
		return monthlySummaryMapper.toResponse(summary, lines);
	}

	private record Totals(BigDecimal totalIncome, BigDecimal totalExpense, BigDecimal net) {
	}

}
