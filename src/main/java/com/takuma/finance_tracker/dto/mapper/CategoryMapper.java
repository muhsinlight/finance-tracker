package com.takuma.finance_tracker.dto.mapper;

import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.dto.CategoryResponse;
import com.takuma.finance_tracker.entity.Category;

@Component
public class CategoryMapper {

	public CategoryResponse toResponse(Category category) {
		return new CategoryResponse(category.getId(), category.getName(), category.getKind(), category.getPayUrl());
	}

}
