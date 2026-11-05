package com.takuma.finance_tracker;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "finance.auth.allowed-emails=family@test.local")
class AllowedEmailAuthTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void outsiderCannotRegisterOrLogin() throws Exception {
		mockMvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"outsider@test.local\",\"password\":\"password12\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Invalid email or password"));

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"outsider@test.local\",\"password\":\"password12\"}"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/v3/api-docs").with(httpBasic("owner@localhost", "seed-owner-pass1")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void listedEmailCanRegisterAndLogin() throws Exception {
		AuthTestSupport.register(mockMvc, "family@test.local", "password12");

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"Family@test.local\",\"password\":\"password12\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.accessToken").exists());
	}

}
