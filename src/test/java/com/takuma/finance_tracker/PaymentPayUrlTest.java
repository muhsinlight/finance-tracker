package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class PaymentPayUrlTest {

	@Autowired
	private MockMvc mockMvc;

	private String token;
	private long accountId;

	@BeforeEach
	void seedData() throws Exception {
		token = AuthTestSupport.registerNewUser(mockMvc);
		accountId = createAccount("Bills", "BANK");
	}

	@Test
	void categoryPayUrlCopiesToPayment() throws Exception {
		long categoryId = createCategory("Internet", "EXPENSE", "https://operator.example/pay");

		mockMvc.perform(post("/api/payments")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "accountId": %d,
						  "categoryId": %d,
						  "amount": 199.90,
						  "direction": "EXPENSE",
						  "occurredOn": "2026-06-01",
						  "description": "Internet faturasi"
						}
						""".formatted(accountId, categoryId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.payUrl").value("https://operator.example/pay"));

		mockMvc.perform(get("/api/payments")
				.header("Authorization", "Bearer " + token)
				.param("withPayUrl", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items", hasSize(1)))
				.andExpect(jsonPath("$.data.items[0].payUrl").value("https://operator.example/pay"));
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

	private long createCategory(String name, String kind, String payUrl) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/categories")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"%s","kind":"%s","payUrl":"%s"}
						""".formatted(name, kind, payUrl)))
				.andExpect(status().isCreated())
				.andReturn();
		Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
		return id.longValue();
	}

}
