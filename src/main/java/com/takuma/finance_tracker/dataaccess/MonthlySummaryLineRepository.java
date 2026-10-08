package com.takuma.finance_tracker.dataaccess;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.takuma.finance_tracker.entity.MonthlySummaryLine;

public interface MonthlySummaryLineRepository extends JpaRepository<MonthlySummaryLine, Long> {

	List<MonthlySummaryLine> findByMonthlySummaryIdOrderByKindAscCategoryNameAsc(Long monthlySummaryId);

}
