package com.takuma.finance_tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.takuma.finance_tracker.dataaccess.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationTest {

	@Autowired
	private Flyway flyway;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Test
	void v1MigrationAndSeedUser() {
		assertEquals("10", flyway.info().current().getVersion().getVersion());
		assertTrue(userRepository.findByEmailIgnoreCase("owner@localhost").isPresent());
	}

	@Test
	void paymentMustUseTheSameUserAsItsAccount() {
		DataIntegrityViolationException rejected = assertThrows(DataIntegrityViolationException.class,
				() -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
					Long ownerId = userRepository.findByEmailIgnoreCase("owner@localhost").orElseThrow().getId();
					Long otherUserId = jdbcTemplate.queryForObject(
							"insert into users (email, password_hash, created_at) values (?, ?, now()) returning id",
							Long.class, "fk-other@localhost", "hash");
					Long accountId = jdbcTemplate.queryForObject(
							"insert into accounts (user_id, name, type, currency, created_at) values (?, ?, 'BANK', 'TRY', now()) returning id",
							Long.class, ownerId, "Fk account");
					Long categoryId = jdbcTemplate.queryForObject(
							"insert into categories (user_id, name, kind, created_at) values (?, ?, 'EXPENSE', now()) returning id",
							Long.class, ownerId, "Fk category");
					jdbcTemplate.update("""
							insert into payments (user_id, account_id, category_id, amount, direction, occurred_on, created_at)
							values (?, ?, ?, 10.00, 'EXPENSE', current_date, now())
							""", otherUserId, accountId, categoryId);
				}));
		assertTrue(rejected.getMostSpecificCause().getMessage().contains("same_user_fk"));
	}

	@Test
	void sameRecurringMonthCannotBeInsertedTwice() {
		DataIntegrityViolationException rejected = assertThrows(DataIntegrityViolationException.class,
				() -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
					Long ownerId = userRepository.findByEmailIgnoreCase("owner@localhost").orElseThrow().getId();
					Long accountId = jdbcTemplate.queryForObject(
							"insert into accounts (user_id, name, type, currency, created_at) values (?, ?, 'BANK', 'TRY', now()) returning id",
							Long.class, ownerId, "Month account");
					Long categoryId = jdbcTemplate.queryForObject(
							"insert into categories (user_id, name, kind, created_at) values (?, ?, 'EXPENSE', now()) returning id",
							Long.class, ownerId, "Month category");
					Long recurringId = jdbcTemplate.queryForObject("""
							insert into recurring_payments
							    (user_id, account_id, category_id, amount, direction, day_of_month, active, created_at)
							values (?, ?, ?, 10.00, 'EXPENSE', 1, true, now())
							returning id
							""", Long.class, ownerId, accountId, categoryId);
					String sql = """
							insert into payments
							    (user_id, account_id, category_id, amount, direction, occurred_on, created_at,
							     recurring_payment_id, applied_year, applied_month)
							values (?, ?, ?, 10.00, 'EXPENSE', current_date, now(), ?, 2026, 10)
							""";
					jdbcTemplate.update(sql, ownerId, accountId, categoryId, recurringId);
					jdbcTemplate.update(sql, ownerId, accountId, categoryId, recurringId);
				}));
		assertTrue(rejected.getMostSpecificCause().getMessage().contains("payments_recurring_month_unique"));
	}

}
