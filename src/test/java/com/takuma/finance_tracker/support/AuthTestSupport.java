package com.takuma.finance_tracker.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

public final class AuthTestSupport {

	private AuthTestSupport() {
	}

	public static String loginSeedOwner(MockMvc mockMvc) throws Exception {
		return login(mockMvc, "owner@localhost", "password");
	}

	public static String registerNewUser(MockMvc mockMvc) throws Exception {
		String email = "user-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
		return register(mockMvc, email, "password12");
	}

	public static String login(MockMvc mockMvc, String email, String password) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
				.andExpect(status().isOk())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
	}

	public static String register(MockMvc mockMvc, String email, String password) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
	}

}
