package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.hasItem;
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
class AccountControllerTest {

	@Autowired
	private MockMvc mockMvc;

	private String token;

	@BeforeEach
	void login() throws Exception {
		token = AuthTestSupport.registerNewUser(mockMvc);
	}

	@Test
	void createThenReadAccount() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Cash\",\"type\":\"CASH\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value(201))
				.andExpect(jsonPath("$.message").value("Account created"))
				.andExpect(jsonPath("$.data.name").value("Cash"))
				.andExpect(jsonPath("$.data.type").value("CASH"))
				.andExpect(jsonPath("$.data.currency").value("TRY"))
				.andExpect(jsonPath("$.data.balance").value(0))
				.andReturn();

		Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(get("/api/accounts/{id}", id.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.name").value("Cash"))
				.andExpect(jsonPath("$.data.balance").value(0));

		mockMvc.perform(get("/api/accounts")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[*].name", hasItem("Cash")));
	}

	@Test
	void duplicateNameReturnsConflict() throws Exception {
		String body = "{\"name\":\"Rent\",\"type\":\"BANK\"}";
		mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Data conflict"))
				.andExpect(jsonPath("$.origin").value("DATA_ACCESS"));
	}

	@Test
	void nonNumericIdReturnsBadRequest() throws Exception {
		mockMvc.perform(get("/api/accounts/abc")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.origin").value("API"));
	}

	@Test
	void unknownPathReturnsNotFound() throws Exception {
		mockMvc.perform(get("/api/nope")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.origin").value("API"));
	}

	@Test
	void balanceReflectsIncomeAndExpense() throws Exception {
		MvcResult account = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"BalanceTest\",\"type\":\"CASH\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number accountId = JsonPath.read(account.getResponse().getContentAsString(), "$.data.id");

		long incomeCategoryId = createCategory("Bonus", "INCOME");
		long expenseCategoryId = createCategory("Coffee", "EXPENSE");

		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 100,
						  "direction": "INCOME",
						  "occurredOn": "2026-03-01"
						}
						""".formatted(accountId.longValue(), incomeCategoryId)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 35.50,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-03-02"
						}
						""".formatted(accountId.longValue(), expenseCategoryId)))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/accounts/{id}", accountId.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.balance").value(64.50));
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

	@Test
	void openingBalanceAddsToPayments() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"StartCash\",\"type\":\"CASH\",\"openingBalance\":1000}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.openingBalance").value(1000))
				.andExpect(jsonPath("$.data.balance").value(1000))
				.andReturn();
		Number accountId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");
		long expenseCategoryId = createCategory("Taxi", "EXPENSE");

		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 250.50,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-03-03"
						}
						""".formatted(accountId.longValue(), expenseCategoryId)))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/accounts/{id}", accountId.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.openingBalance").value(1000))
				.andExpect(jsonPath("$.data.balance").value(749.50));

		mockMvc.perform(put("/api/accounts/{id}", accountId.longValue())
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"StartCash\",\"type\":\"CASH\",\"openingBalance\":2000}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.openingBalance").value(2000))
				.andExpect(jsonPath("$.data.balance").value(1749.50));
	}

	@Test
	void updateAndDeleteEmptyAccount() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Wallet\",\"type\":\"CASH\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(put("/api/accounts/{id}", id.longValue())
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Wallet Renamed\",\"type\":\"BANK\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Account updated"))
				.andExpect(jsonPath("$.data.name").value("Wallet Renamed"))
				.andExpect(jsonPath("$.data.type").value("BANK"));

		mockMvc.perform(delete("/api/accounts/{id}", id.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Account deleted"));

		mockMvc.perform(get("/api/accounts/{id}", id.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void deleteAccountWithPaymentReturnsBadRequest() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"BusyJar\",\"type\":\"CASH\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number accountId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");
		long categoryId = createCategory("Snack", "EXPENSE");

		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 10,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-04-01"
						}
						""".formatted(accountId.longValue(), categoryId)))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/api/accounts/{id}", accountId.longValue())
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Invalid request"));
	}

	@Test
	void missingAccountReturnsNotFound() throws Exception {
		mockMvc.perform(get("/api/accounts/99999")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.origin").value("API"));
	}

}
