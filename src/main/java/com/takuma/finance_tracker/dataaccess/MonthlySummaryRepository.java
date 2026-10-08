package com.takuma.finance_tracker.dataaccess;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.takuma.finance_tracker.entity.MonthlySummary;

public interface MonthlySummaryRepository extends JpaRepository<MonthlySummary, Long> {

	Optional<MonthlySummary> findByUserIdAndSummaryYearAndSummaryMonth(Long userId, int year, int month);

	List<MonthlySummary> findByUserIdOrderBySummaryYearDescSummaryMonthDesc(Long userId);

}
