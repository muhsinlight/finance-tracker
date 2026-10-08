package com.takuma.finance_tracker.service;

import java.util.List;

import com.takuma.finance_tracker.dto.CategoryResponse;
import com.takuma.finance_tracker.dto.CreateCategoryRequest;
import com.takuma.finance_tracker.dto.UpdateCategoryRequest;

public interface CategoryService {

	CategoryResponse create(CreateCategoryRequest request);

	List<CategoryResponse> list();

	CategoryResponse update(Long id, UpdateCategoryRequest request);

	void delete(Long id);

}
