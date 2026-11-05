package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Assumptions;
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
import com.takuma.finance_tracker.service.RecurringPaymentService;
import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RecurringPaymentTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private RecurringPaymentService recurringPaymentService;

	@Autowired
	private Clock clock;

	private String token;
	private long accountId;
	private long categoryId;

	@BeforeEach
	void seedData() throws Exception {
		token = AuthTestSupport.registerNewUser(mockMvc);
		accountId = createAccount();
		categoryId = createCategory();
	}

	@Test
	void dueTemplateCreatesOnePaymentAndDeleteKeepsIt() throws Exception {
		LocalDate today = LocalDate.now(clock);
		mockMvc.perform(post("/api/payments/recurring")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(template(today.getDayOfMonth(), "1200")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.active").value(true))
				.andExpect(jsonPath("$.data.lastAppliedYear").value(today.getYear()))
				.andExpect(jsonPath("$.data.lastAppliedMonth").value(today.getMonthValue()));

		assertPaymentCount(1);
		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token))
				.andExpect(jsonPath("$.data.items[0].occurredOn").value(today.toString()))
				.andExpect(jsonPath("$.data.items[0].amount").value(1200));

		recurringPaymentService.applyDue();
		assertPaymentCount(1);

		Number recurringId = JsonPath.read(mockMvc.perform(get("/api/payments/recurring")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString(), "$.data[0].id");

		mockMvc.perform(delete("/api/payments/recurring/{id}", recurringId.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		assertPaymentCount(1);
	}

	@Test
	void futureDayWaitsUntilUpdatedToToday() throws Exception {
		LocalDate today = LocalDate.now(clock);
		YearMonth month = YearMonth.from(today);
		Assumptions.assumeTrue(today.getDayOfMonth() < month.lengthOfMonth());
		int tomorrow = today.getDayOfMonth() + 1;

		MvcResult created = mockMvc.perform(post("/api/payments/recurring")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(template(tomorrow, "90")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.lastAppliedYear").value(nullValue()))
				.andReturn();
		assertPaymentCount(0);

		mockMvc.perform(delete("/api/accounts/{id}", accountId)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());

		Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");
		mockMvc.perform(put("/api/payments/recurring/{id}", id.longValue())
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(template(today.getDayOfMonth(), "90")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.lastAppliedMonth").value(today.getMonthValue()));
		assertPaymentCount(1);
	}

	@Test
	void pastDayStartsNextMonth() throws Exception {
		LocalDate today = LocalDate.now(clock);
		Assumptions.assumeTrue(today.getDayOfMonth() > 1);

		mockMvc.perform(post("/api/payments/recurring")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(template(today.getDayOfMonth() - 1, "300")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.lastAppliedMonth").value(today.getMonthValue()));
		assertPaymentCount(0);

		recurringPaymentService.applyDue();
		assertPaymentCount(0);
	}

	private String template(int dayOfMonth, String amount) {
		return """
				{
				  "accountId": %d,
				  "categoryId": %d,
				  "amount": %s,
				  "direction": "EXPENSE",
				  "dayOfMonth": %d,
				  "description": "Rent",
				  "active": true
				}
				""".formatted(accountId, categoryId, amount, dayOfMonth);
	}

	private void assertPaymentCount(int count) throws Exception {
		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(count));
	}

	private long createAccount() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Rent account\",\"type\":\"BANK\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

	private long createCategory() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/categories")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Rent\",\"kind\":\"EXPENSE\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

}
