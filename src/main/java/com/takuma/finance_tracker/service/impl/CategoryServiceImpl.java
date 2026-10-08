package com.takuma.finance_tracker.service.impl;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.takuma.finance_tracker.core.PayUrl;
import com.takuma.finance_tracker.dataaccess.CategoryRepository;
import com.takuma.finance_tracker.dataaccess.PaymentRepository;
import com.takuma.finance_tracker.dataaccess.RecurringPaymentRepository;
import com.takuma.finance_tracker.dto.CategoryResponse;
import com.takuma.finance_tracker.dto.CreateCategoryRequest;
import com.takuma.finance_tracker.dto.UpdateCategoryRequest;
import com.takuma.finance_tracker.dto.mapper.CategoryMapper;
import com.takuma.finance_tracker.entity.Category;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.exception.NotFoundException;
import com.takuma.finance_tracker.service.CategoryService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;

@Service
public class CategoryServiceImpl implements CategoryService {

	private final CategoryRepository categoryRepository;
	private final PaymentRepository paymentRepository;
	private final RecurringPaymentRepository recurringPaymentRepository;
	private final CategoryMapper categoryMapper;
	private final Clock clock;
	private final CurrentUserProvider currentUserProvider;

	public CategoryServiceImpl(CategoryRepository categoryRepository, PaymentRepository paymentRepository,
			RecurringPaymentRepository recurringPaymentRepository, CategoryMapper categoryMapper, Clock clock,
			CurrentUserProvider currentUserProvider) {
		this.categoryRepository = categoryRepository;
		this.paymentRepository = paymentRepository;
		this.recurringPaymentRepository = recurringPaymentRepository;
		this.categoryMapper = categoryMapper;
		this.clock = clock;
		this.currentUserProvider = currentUserProvider;
	}

	@Override
	@Transactional
	public CategoryResponse create(CreateCategoryRequest request) {
		Category category = Category.create(currentUserProvider.userId(), request.name(), request.kind(),
				PayUrl.normalize(request.payUrl()), clock.instant());
		return categoryMapper.toResponse(categoryRepository.save(category));
	}

	@Override
	@Transactional(readOnly = true)
	public List<CategoryResponse> list() {
		List<CategoryResponse> responses = new ArrayList<>();
		for (Category category : categoryRepository.findByUserIdOrderByIdAsc(currentUserProvider.userId())) {
			responses.add(categoryMapper.toResponse(category));
		}
		return responses;
	}

	@Override
	@Transactional
	public CategoryResponse update(Long id, UpdateCategoryRequest request) {
		Long userId = currentUserProvider.userId();
		Category category = categoryRepository.findByIdAndUserId(id, userId).orElseThrow(NotFoundException::new);
		if (category.getKind() != request.kind() && inUse(userId, id)) {
			throw new InvalidRequestException();
		}
		category.replace(request.name(), request.kind(), PayUrl.normalize(request.payUrl()));
		return categoryMapper.toResponse(category);
	}

	@Override
	@Transactional
	public void delete(Long id) {
		Long userId = currentUserProvider.userId();
		Category category = categoryRepository.findByIdAndUserId(id, userId).orElseThrow(NotFoundException::new);
		if (inUse(userId, id)) {
			throw new InvalidRequestException();
		}
		categoryRepository.delete(category);
	}

	private boolean inUse(Long userId, Long categoryId) {
		return paymentRepository.existsByUserIdAndCategoryId(userId, categoryId)
				|| recurringPaymentRepository.existsByUserIdAndCategoryId(userId, categoryId);
	}

}
