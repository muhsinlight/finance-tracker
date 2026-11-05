package com.takuma.finance_tracker;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void registerLoginLogout() throws Exception {
		String token = AuthTestSupport.register(mockMvc, "alice@test.local", "password12");

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"alice@test.local\",\"password\":\"password12\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.accessToken").exists());

		mockMvc.perform(post("/api/auth/logout")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Logged out"));
	}

	@Test
	void duplicateEmailReturnsConflict() throws Exception {
		AuthTestSupport.register(mockMvc, "bob@test.local", "password12");

		mockMvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"bob@test.local\",\"password\":\"another12\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Email already taken"))
				.andExpect(jsonPath("$.origin").value("DATA_ACCESS"));
	}

	@Test
	void duplicateEmailIgnoresCase() throws Exception {
		AuthTestSupport.register(mockMvc, "case@test.local", "password12");

		mockMvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"Case@test.local\",\"password\":\"another12\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Email already taken"));
	}

	@Test
	void passwordCodeWithMailDisabledReturnsServiceUnavailable() throws Exception {
		String token = AuthTestSupport.registerNewUser(mockMvc);

		mockMvc.perform(post("/api/auth/password/code")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.detail").value("Mail unavailable"))
				.andExpect(jsonPath("$.origin").value("API"));
	}

	@Test
	void seedOwnerCanLogin() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"owner@localhost\",\"password\":\"seed-owner-pass1\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.tokenType").value("Bearer"));
	}

	@Test
	void seedOwnerDefaultPasswordIsReplaced() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"owner@localhost\",\"password\":\"password\"}"))
				.andExpect(status().isUnauthorized());
	}

}
