package com.takuma.finance_tracker.dataaccess;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.takuma.finance_tracker.entity.MonthlySummary;

import jakarta.persistence.LockModeType;

public interface MonthlySummaryRepository extends JpaRepository<MonthlySummary, Long> {

	Optional<MonthlySummary> findByUserIdAndSummaryYearAndSummaryMonth(Long userId, int year, int month);

	List<MonthlySummary> findByUserIdOrderBySummaryYearDescSummaryMonthDesc(Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select summary from MonthlySummary summary where summary.id = :id")
	Optional<MonthlySummary> findLockedById(@Param("id") Long id);

}
