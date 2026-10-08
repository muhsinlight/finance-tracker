package com.takuma.finance_tracker.dataaccess;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.takuma.finance_tracker.core.CategoryKind;
import com.takuma.finance_tracker.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByIdAndUserId(Long id, Long userId);

	boolean existsByUserIdAndAccountId(Long userId, Long accountId);

	boolean existsByUserIdAndCategoryId(Long userId, Long categoryId);

	@Query("""
			select p
			from Payment p
			where p.userId = :userId
			  and p.occurredOn >= :from
			  and p.occurredOn <= :to
			  and (:allAccounts = true or p.accountId = :accountId)
			  and (:withPayUrl = false or p.payUrl is not null)
			order by p.occurredOn desc, p.id desc
			""")
	Page<Payment> findPage(@Param("userId") Long userId, @Param("accountId") long accountId,
			@Param("allAccounts") boolean allAccounts, @Param("from") LocalDate from, @Param("to") LocalDate to,
			@Param("withPayUrl") boolean withPayUrl, Pageable pageable);

	@Query("""
			select new com.takuma.finance_tracker.dataaccess.CategoryTotal(
			       p.categoryId,
			       p.direction,
			       cast(coalesce(sum(p.amount), 0) as big_decimal))
			from Payment p
			where p.userId = :userId and p.occurredOn between :from and :to
			group by p.categoryId, p.direction
			""")
	List<CategoryTotal> sumByCategoryAndDirection(@Param("userId") Long userId, @Param("from") LocalDate from,
			@Param("to") LocalDate to);

	@Query("""
			select coalesce(sum(case when p.direction = :income then p.amount else -p.amount end), 0)
			from Payment p
			where p.userId = :userId and p.accountId = :accountId
			""")
	BigDecimal sumBalanceByUserIdAndAccountId(@Param("userId") Long userId, @Param("accountId") Long accountId,
			@Param("income") CategoryKind income);

	@Query("""
			select new com.takuma.finance_tracker.dataaccess.AccountBalance(
			       p.accountId,
			       cast(coalesce(sum(case when p.direction = :income then p.amount else -p.amount end), 0) as big_decimal))
			from Payment p
			where p.userId = :userId
			group by p.accountId
			""")
	List<AccountBalance> sumBalancesByUserId(@Param("userId") Long userId, @Param("income") CategoryKind income);

}
