package com.takuma.finance_tracker;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
		"finance.auth.rate-limit.max-requests=2",
		"finance.auth.rate-limit.window-seconds=60"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthRateLimitTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void tooManyLoginAttemptsReturn429() throws Exception {
		String body = "{\"email\":\"rate@test.local\",\"password\":\"wrongpass1\"}";
		for (int i = 0; i < 2; i++) {
			mockMvc.perform(post("/api/auth/login")
					.contentType(MediaType.APPLICATION_JSON)
					.content(body))
					.andExpect(status().isUnauthorized());
		}
		mockMvc.perform(post("/api/auth/login")
				.header("X-Forwarded-For", "203.0.113.8")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.status").value(429))
				.andExpect(jsonPath("$.origin").value("API"));
	}

}
