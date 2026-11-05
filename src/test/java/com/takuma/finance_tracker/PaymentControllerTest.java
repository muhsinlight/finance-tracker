package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PaymentControllerTest {

	@Autowired
	private MockMvc mockMvc;

	private String token;
	private Long accountId;
	private Long expenseCategoryId;

	@BeforeEach
	void seedData() throws Exception {
		token = AuthTestSupport.registerNewUser(mockMvc);
		accountId = createAccount("Wallet", "CASH");
		expenseCategoryId = createCategory("Food", "EXPENSE");
	}

	@Test
	void createAndFilterPayment() throws Exception {
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 12.345,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-02-01",
						  "description": "Lunch"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.amount").value(12.35));

		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token)
				.param("accountId", accountId.toString())
				.param("from", "2026-02-01")
				.param("to", "2026-02-01"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items", hasSize(1)))
				.andExpect(jsonPath("$.data.items[0].description").value("Lunch"))
				.andExpect(jsonPath("$.data.page").value(0))
				.andExpect(jsonPath("$.data.size").value(20));

		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items", hasSize(1)));
	}

	@Test
	void updateAndDeletePayment() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 50,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-04-10"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isCreated())
				.andReturn();
		Number paymentId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(put("/api/payments/{id}", paymentId.longValue())
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 75.25,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-04-11",
						  "description": "Fixed"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.amount").value(75.25))
				.andExpect(jsonPath("$.data.description").value("Fixed"));

		mockMvc.perform(delete("/api/payments/{id}", paymentId.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Payment deleted"));

		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token)
				.param("from", "2026-04-01")
				.param("to", "2026-04-30"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(0));
	}

	@Test
	void wrongCategoryDirectionReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 10,
						  "direction": "INCOME",
						  "occurredOn": "2026-02-01"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.origin").value("API"));
	}

	@Test
	void zeroAmountReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 0,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-02-01"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.origin").value("API"));
	}

	@Test
	void fromAfterToReturnsBadRequest() throws Exception {
		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token)
				.param("from", "2026-03-01")
				.param("to", "2026-02-01"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void tooLargeAmountReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 100000000000000000000,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-02-01"
						}
						""".formatted(accountId, expenseCategoryId)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Invalid request: amount"));
	}

	private Long createAccount(String name, String type) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"type\":\"" + type + "\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

	private Long createCategory(String name, String kind) throws Exception {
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
