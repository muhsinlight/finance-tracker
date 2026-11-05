package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.takuma.finance_tracker.service.MonthlySummaryService;
import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MonthlySummaryControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MonthlySummaryService monthlySummaryService;

	@Autowired
	private Clock clock;

	private String token;
	private long accountId;
	private long incomeCategoryId;
	private long expenseCategoryId;

	@BeforeEach
	void seedData() throws Exception {
		token = AuthTestSupport.registerNewUser(mockMvc);
		accountId = createAccount("Main", "BANK");
		incomeCategoryId = createCategory("Salary", "INCOME");
		expenseCategoryId = createCategory("Rent", "EXPENSE");
	}

	@Test
	void monthlySummaryAfterClose() throws Exception {
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 1000,
						  "direction": "INCOME",
						  "occurredOn": "2026-05-05"
						}
						""".formatted(accountId, incomeCategoryId)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 400,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-05-10"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isCreated());

		monthlySummaryService.closeMonthForAllUsers(YearMonth.of(2026, 5));

		mockMvc.perform(get("/api/monthly-summaries/2026/5")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalIncome").value(1000))
				.andExpect(jsonPath("$.data.totalExpense").value(400))
				.andExpect(jsonPath("$.data.netAmount").value(600))
				.andExpect(jsonPath("$.data.emailedAt").doesNotExist())
				.andExpect(jsonPath("$.data.lines", hasSize(2)));

		mockMvc.perform(get("/api/monthly-summaries")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", hasSize(1)))
				.andExpect(jsonPath("$.data[0].year").value(2026))
				.andExpect(jsonPath("$.data[0].month").value(5));
	}

	@Test
	void currentMonthIgnoresOtherMonths() throws Exception {
		YearMonth now = YearMonth.from(LocalDate.now(clock));
		postPayment(incomeCategoryId, "INCOME", "800", now.atDay(1));
		postPayment(expenseCategoryId, "EXPENSE", "200", now.atDay(Math.min(2, now.lengthOfMonth())));
		postPayment(incomeCategoryId, "INCOME", "5000", now.minusMonths(1).atDay(1));

		mockMvc.perform(get("/api/monthly-summaries/current")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.year").value(now.getYear()))
				.andExpect(jsonPath("$.data.month").value(now.getMonthValue()))
				.andExpect(jsonPath("$.data.totalIncome").value(800))
				.andExpect(jsonPath("$.data.totalExpense").value(200))
				.andExpect(jsonPath("$.data.netAmount").value(600))
				.andExpect(jsonPath("$.data.lines", hasSize(2)));
	}

	private void postPayment(long categoryId, String direction, String amount, LocalDate occurredOn) throws Exception {
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": %s,
						  "direction": "%s",
						  "occurredOn": "%s"
						}
						""".formatted(accountId, categoryId, amount, direction, occurredOn)))
				.andExpect(status().isCreated());
	}

	private long createAccount(String name, String type) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"type\":\"" + type + "\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

	private long createCategory(String name, String kind) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/categories")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"kind\":\"" + kind + "\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

}
