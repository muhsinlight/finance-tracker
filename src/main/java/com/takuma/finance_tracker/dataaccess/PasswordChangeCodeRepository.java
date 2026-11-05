package com.takuma.finance_tracker.dataaccess;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.takuma.finance_tracker.entity.PasswordChangeCode;

import jakarta.persistence.LockModeType;

public interface PasswordChangeCodeRepository extends JpaRepository<PasswordChangeCode, Long> {

	Optional<PasswordChangeCode> findByUserId(Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select code from PasswordChangeCode code where code.userId = :userId")
	Optional<PasswordChangeCode> findLockedByUserId(@Param("userId") Long userId);

}
