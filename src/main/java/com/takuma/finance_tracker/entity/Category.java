package com.takuma.finance_tracker.entity;

import java.time.Instant;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.exception.InvalidRequestException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories")
public class Category {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 80)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private CategoryKind kind;

	@Column(name = "pay_url", length = 2048)
	private String payUrl;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Category() {
	}

	public static Category create(Long userId, String name, CategoryKind kind, String payUrl, Instant createdAt) {
		if (userId == null || kind == null || createdAt == null || name == null || name.isBlank()) {
			throw new InvalidRequestException();
		}
		Category category = new Category();
		category.userId = userId;
		category.name = name.trim();
		category.kind = kind;
		category.payUrl = payUrl;
		category.createdAt = createdAt;
		return category;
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

	public void replace(String name, CategoryKind kind, String payUrl) {
		if (kind == null || name == null || name.isBlank()) {
			throw new InvalidRequestException();
		}
		this.name = name.trim();
		this.kind = kind;
		this.payUrl = payUrl;
	}

}
