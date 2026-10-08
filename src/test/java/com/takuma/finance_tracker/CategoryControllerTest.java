package com.takuma.finance_tracker;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class CategoryControllerTest {

	@Autowired
	private MockMvc mockMvc;

	private String token;

	@BeforeEach
	void login() throws Exception {
		token = AuthTestSupport.registerNewUser(mockMvc);
	}

	@Test
	void updateNameAndDeleteEmptyCategory() throws Exception {
		long id = createCategory("Food", "EXPENSE");

		mockMvc.perform(put("/api/categories/{id}", id)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Groceries","kind":"EXPENSE","payUrl":"https://pay.example/groceries"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Category updated"))
				.andExpect(jsonPath("$.data.name").value("Groceries"))
				.andExpect(jsonPath("$.data.payUrl").value("https://pay.example/groceries"));

		mockMvc.perform(delete("/api/categories/{id}", id)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Category deleted"));
	}

	@Test
	void usedCategoryRejectsKindChangeAndDelete() throws Exception {
		long accountId = createAccount();
		long categoryId = createCategory("Rent", "EXPENSE");
		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 50,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-02-01"
						}
						""".formatted(accountId, categoryId)))
				.andExpect(status().isCreated());

		mockMvc.perform(put("/api/categories/{id}", categoryId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Rent\",\"kind\":\"INCOME\"}"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(delete("/api/categories/{id}", categoryId)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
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

	private long createAccount() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/accounts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Main\",\"type\":\"BANK\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

}
