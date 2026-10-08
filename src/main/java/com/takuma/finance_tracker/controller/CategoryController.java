package com.takuma.finance_tracker.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.takuma.finance_tracker.dto.ApiResponse;
import com.takuma.finance_tracker.dto.CategoryResponse;
import com.takuma.finance_tracker.dto.CreateCategoryRequest;
import com.takuma.finance_tracker.dto.UpdateCategoryRequest;
import com.takuma.finance_tracker.service.CategoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

	private final CategoryService categoryService;

	public CategoryController(CategoryService categoryService) {
		this.categoryService = categoryService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CreateCategoryRequest request) {
		return ApiResponse.<CategoryResponse>builder()
				.status(HttpStatus.CREATED)
				.message("Category created")
				.data(categoryService.create(request))
				.response();
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<CategoryResponse>>> list() {
		return ApiResponse.<List<CategoryResponse>>builder()
				.data(categoryService.list())
				.response();
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<CategoryResponse>> update(@PathVariable Long id,
			@Valid @RequestBody UpdateCategoryRequest request) {
		return ApiResponse.<CategoryResponse>builder()
				.message("Category updated")
				.data(categoryService.update(id, request))
				.response();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<String>> delete(@PathVariable Long id) {
		categoryService.delete(id);
		return ApiResponse.<String>builder()
				.message("Category deleted")
				.data("Category removed")
				.response();
	}

}
