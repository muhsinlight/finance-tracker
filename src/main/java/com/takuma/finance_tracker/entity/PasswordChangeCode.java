package com.takuma.finance_tracker.entity;

import java.time.Instant;

import com.takuma.finance_tracker.exception.InvalidRequestException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "password_change_codes")
public class PasswordChangeCode {

	private static final int MAX_ATTEMPTS = 5;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false, unique = true)
	private Long userId;

	@Column(name = "code_hash", nullable = false)
	private String codeHash;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "failed_attempts", nullable = false)
	private int failedAttempts;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected PasswordChangeCode() {
	}

	public static PasswordChangeCode issue(Long userId, String codeHash, Instant createdAt, Instant expiresAt) {
		if (userId == null || codeHash == null || codeHash.isBlank() || createdAt == null || expiresAt == null) {
			throw new InvalidRequestException();
		}
		PasswordChangeCode code = new PasswordChangeCode();
		code.userId = userId;
		code.codeHash = codeHash;
		code.createdAt = createdAt;
		code.expiresAt = expiresAt;
		code.failedAttempts = 0;
		return code;
	}

	public String getCodeHash() {
		return codeHash;
	}

	public boolean isExpired(Instant now) {
		return !expiresAt.isAfter(now);
	}

	public void recordFailedAttempt() {
		this.failedAttempts++;
	}

	public boolean tooManyAttempts() {
		return failedAttempts >= MAX_ATTEMPTS;
	}

	public void replace(String codeHash, Instant createdAt, Instant expiresAt) {
		if (codeHash == null || codeHash.isBlank() || createdAt == null || expiresAt == null) {
			throw new InvalidRequestException();
		}
		this.codeHash = codeHash;
		this.createdAt = createdAt;
		this.expiresAt = expiresAt;
		this.failedAttempts = 0;
	}

}
