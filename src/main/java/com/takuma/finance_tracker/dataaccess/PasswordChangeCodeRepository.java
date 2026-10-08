package com.takuma.finance_tracker.dataaccess;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.takuma.finance_tracker.entity.PasswordChangeCode;

public interface PasswordChangeCodeRepository extends JpaRepository<PasswordChangeCode, Long> {

	Optional<PasswordChangeCode> findByUserId(Long userId);

}
