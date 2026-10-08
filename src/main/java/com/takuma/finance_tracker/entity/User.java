package com.takuma.finance_tracker.entity;

import java.time.Instant;

import com.takuma.finance_tracker.core.UserRole;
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
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(name = "password_hash", nullable = false)
	private String passwordHash;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "token_version", nullable = false)
	private int tokenVersion;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private UserRole role;

	protected User() {
	}

	public static User registerNew(String email, String passwordHash, Instant createdAt) {
		User user = new User();
		user.email = email.trim().toLowerCase();
		user.passwordHash = passwordHash;
		user.createdAt = createdAt;
		user.tokenVersion = 1;
		user.role = UserRole.USER;
		return user;
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public int getTokenVersion() {
		return tokenVersion;
	}

	public UserRole getRole() {
		return role;
	}

	public boolean acceptsTokenVersion(Integer tokenVersion) {
		int presented = tokenVersion == null ? 1 : tokenVersion;
		return presented == this.tokenVersion;
	}

	public void changePassword(String passwordHash) {
		if (passwordHash == null || passwordHash.isBlank()) {
			throw new InvalidRequestException();
		}
		this.passwordHash = passwordHash;
		this.tokenVersion++;
	}

}
