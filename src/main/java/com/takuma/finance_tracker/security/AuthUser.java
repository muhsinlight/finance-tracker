package com.takuma.finance_tracker.security;

public record AuthUser(Long userId, String email, Integer tokenVersion) {
}
