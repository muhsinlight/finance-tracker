package com.takuma.finance_tracker.dataaccess;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.takuma.finance_tracker.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	List<Category> findByUserIdOrderByIdAsc(Long userId);

	Optional<Category> findByIdAndUserId(Long id, Long userId);

}
