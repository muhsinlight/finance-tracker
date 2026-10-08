package com.takuma.finance_tracker.dataaccess;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.takuma.finance_tracker.entity.Account;

public interface AccountRepository extends JpaRepository<Account, Long> {

	List<Account> findByUserIdOrderByIdAsc(Long userId);

	Optional<Account> findByIdAndUserId(Long id, Long userId);

}
