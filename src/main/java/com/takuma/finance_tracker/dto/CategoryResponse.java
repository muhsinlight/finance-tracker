package com.takuma.finance_tracker.dto;

import com.takuma.finance_tracker.core.CategoryKind;

public class CategoryResponse {

	private final Long id;
	private final String name;
	private final CategoryKind kind;
	private final String payUrl;

	public CategoryResponse(Long id, String name, CategoryKind kind, String payUrl) {
		this.id = id;
		this.name = name;
		this.kind = kind;
		this.payUrl = payUrl;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public CategoryKind getKind() {
		return kind;
	}

	public String getPayUrl() {
		return payUrl;
	}

}
