package com.takuma.finance_tracker;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.YearMonth;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.takuma.finance_tracker.dataaccess.MonthlySummaryRepository;
import com.takuma.finance_tracker.dataaccess.UserRepository;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;
import com.takuma.finance_tracker.entity.User;
import com.takuma.finance_tracker.mail.MonthlySummaryMailSender;
import com.takuma.finance_tracker.mail.ResendEmailClient;
import com.takuma.finance_tracker.service.MonthlySummaryService;
import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, MonthlySummaryMailSendTest.SlowMailSender.class })
class MonthlySummaryMailSendTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MonthlySummaryService monthlySummaryService;

	@Autowired
	private MonthlySummaryRepository monthlySummaryRepository;

	@Autowired
	private UserRepository userRepository;

	private String userEmail;
	private long accountId;
	private long categoryId;

	@BeforeEach
	void seedData() throws Exception {
		userEmail = "mail-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
		String token = AuthTestSupport.register(mockMvc, userEmail, "password12");
		accountId = createAccount(token);
		categoryId = createCategory(token);
		SlowMailSender.sendsByEmail.clear();
		SlowMailSender.failEmail = null;
	}

	@Test
	void concurrentCloseSendsOneMailPerUser() throws Exception {
		postPayment("2026-06-05", "100");
		YearMonth month = YearMonth.of(2026, 6);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			pool.submit(() -> {
				awaitStart(start);
				monthlySummaryService.closeMonthForAllUsers(month);
			});
			pool.submit(() -> {
				awaitStart(start);
				monthlySummaryService.closeMonthForAllUsers(month);
			});
			start.countDown();
			pool.shutdown();
			pool.awaitTermination(30, TimeUnit.SECONDS);
		}
		finally {
			pool.shutdownNow();
		}

		User user = userRepository.findByEmailIgnoreCase(userEmail).orElseThrow();
		var summary = monthlySummaryRepository
				.findByUserIdAndSummaryYearAndSummaryMonth(user.getId(), 2026, 6)
				.orElseThrow();
		assertNotNull(summary.getEmailedAt());
		org.junit.jupiter.api.Assertions.assertEquals(1, sendsFor(userEmail));
	}

	@Test
	void failedMailClearsEmailedAtForRetry() throws Exception {
		postPayment("2026-07-10", "50");
		SlowMailSender.failEmail = userEmail;
		monthlySummaryService.closeMonthForAllUsers(YearMonth.of(2026, 7));

		User user = userRepository.findByEmailIgnoreCase(userEmail).orElseThrow();
		var summary = monthlySummaryRepository
				.findByUserIdAndSummaryYearAndSummaryMonth(user.getId(), 2026, 7)
				.orElseThrow();
		assertNull(summary.getEmailedAt());

		SlowMailSender.failEmail = null;
		monthlySummaryService.closeMonthForAllUsers(YearMonth.of(2026, 7));
		assertNotNull(monthlySummaryRepository
				.findByUserIdAndSummaryYearAndSummaryMonth(user.getId(), 2026, 7)
				.orElseThrow()
				.getEmailedAt());
		org.junit.jupiter.api.Assertions.assertEquals(2, sendsFor(userEmail));
	}

	private static int sendsFor(String email) {
		return SlowMailSender.sendsByEmail.getOrDefault(email, 0);
	}

	private void awaitStart(CountDownLatch start) {
		try {
			start.await();
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private void postPayment(String occurredOn, String amount) throws Exception {
		mockMvc.perform(post("/api/payments")
				.contentType(MediaType.APPLICATION_JSON)
				.header("Authorization", "Bearer " + AuthTestSupport.login(mockMvc, userEmail, "password12"))
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": %s,
						  "direction": "EXPENSE",
						  "occurredOn": "%s"
						}
						""".formatted(accountId, categoryId, amount, occurredOn)))
				.andExpect(status().isCreated());
	}

	private long createAccount(String token) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Mail account\",\"type\":\"BANK\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

	private long createCategory(String token) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/categories")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Bills\",\"kind\":\"EXPENSE\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

	@TestConfiguration
	static class SlowMailSender {

		static final ConcurrentHashMap<String, Integer> sendsByEmail = new ConcurrentHashMap<>();
		static volatile String failEmail;

		@Bean
		@Primary
		MonthlySummaryMailSender slowMonthlySummaryMailSender(ResendEmailClient resendEmailClient,
				@Value("${finance.mail.from}") String fromAddress) {
			return new MonthlySummaryMailSender(resendEmailClient, fromAddress, true) {
				@Override
				public void send(String toEmail, MonthlySummaryResponse summary) {
					sendsByEmail.merge(toEmail, 1, Integer::sum);
					try {
						Thread.sleep(200);
					}
					catch (InterruptedException exception) {
						Thread.currentThread().interrupt();
					}
					if (toEmail.equals(failEmail)) {
						failEmail = null;
						throw new IllegalStateException("mail failed");
					}
				}
			};
		}

	}

}
