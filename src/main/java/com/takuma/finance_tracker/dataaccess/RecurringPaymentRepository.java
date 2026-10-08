package com.takuma.finance_tracker.dataaccess;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.takuma.finance_tracker.entity.RecurringPayment;

import jakarta.persistence.LockModeType;

public interface RecurringPaymentRepository extends JpaRepository<RecurringPayment, Long> {

	List<RecurringPayment> findByUserIdOrderByIdAsc(Long userId);

	Optional<RecurringPayment> findByIdAndUserId(Long id, Long userId);

	List<RecurringPayment> findByActiveTrueOrderByIdAsc();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select payment from RecurringPayment payment where payment.id = :id")
	Optional<RecurringPayment> findLockedById(@Param("id") Long id);

	boolean existsByUserIdAndAccountId(Long userId, Long accountId);

	boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);

}
