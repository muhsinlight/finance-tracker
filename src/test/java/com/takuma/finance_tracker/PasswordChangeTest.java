package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.takuma.finance_tracker.mail.ResendEmailClient;
import com.takuma.finance_tracker.service.support.PasswordChangeCodeFactory;
import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, PasswordChangeTest.FixedPasswordCode.class })
@TestPropertySource(properties = "finance.mail.enabled=true")
class PasswordChangeTest {

	private static final String CODE = "482913";

	@Autowired
	private MockMvc mockMvc;

	@BeforeEach
	void clearCapturedMail() {
		FixedPasswordCode.lastText.set(null);
	}

	@Test
	void codeInMailChangesPassword() throws Exception {
		String email = email();
		String token = AuthTestSupport.register(mockMvc, email, "password12");

		mockMvc.perform(post("/api/auth/password/code"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/api/auth/password/code")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Password code sent"))
				.andExpect(content().string(not(containsString(CODE))));

		assertNotNull(FixedPasswordCode.lastText.get());
		assertTrue(FixedPasswordCode.lastText.get().contains(CODE));

		mockMvc.perform(post("/api/auth/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"000000\",\"newPassword\":\"newpassword1\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Invalid request"));

		AuthTestSupport.login(mockMvc, email, "password12");

		String changed = mockMvc.perform(post("/api/auth/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + CODE + "\",\"newPassword\":\"newpassword1\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Password changed"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String newToken = JsonPath.read(changed, "$.data.accessToken");

		mockMvc.perform(get("/api/accounts")
				.header("Authorization", "Bearer " + newToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/accounts")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"password12\"}"))
				.andExpect(status().isUnauthorized());

		AuthTestSupport.login(mockMvc, email, "newpassword1");

		mockMvc.perform(post("/api/auth/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + CODE + "\",\"newPassword\":\"anotherpass1\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void fiveWrongCodesInvalidateTheCode() throws Exception {
		String email = email();
		String token = AuthTestSupport.register(mockMvc, email, "password12");
		sendCode(token);

		for (int i = 0; i < 5; i++) {
			mockMvc.perform(post("/api/auth/password")
					.header("Authorization", "Bearer " + token)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"code\":\"000000\",\"newPassword\":\"newpassword1\"}"))
					.andExpect(status().isBadRequest());
		}

		mockMvc.perform(post("/api/auth/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + CODE + "\",\"newPassword\":\"newpassword1\"}"))
				.andExpect(status().isBadRequest());

		sendCode(token);

		mockMvc.perform(post("/api/auth/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + CODE + "\",\"newPassword\":\"newpassword1\"}"))
				.andExpect(status().isOk());

		AuthTestSupport.login(mockMvc, email, "newpassword1");
	}

	@Test
	void shortPasswordIsRejected() throws Exception {
		String token = AuthTestSupport.register(mockMvc, email(), "password12");
		sendCode(token);

		mockMvc.perform(post("/api/auth/password")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"code\":\"" + CODE + "\",\"newPassword\":\"short\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Invalid request: newPassword"));
	}

	private void sendCode(String token) throws Exception {
		mockMvc.perform(post("/api/auth/password/code")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
	}

	private String email() {
		return "pw-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
	}

	@TestConfiguration
	static class FixedPasswordCode {

		static final AtomicReference<String> lastText = new AtomicReference<>();

		@Bean
		@Primary
		PasswordChangeCodeFactory fixedPasswordChangeCodeFactory() {
			return new PasswordChangeCodeFactory() {
				@Override
				public String nextCode() {
					return CODE;
				}
			};
		}

		@Bean
		@Primary
		ResendEmailClient capturingResendEmailClient() {
			return new ResendEmailClient("re_test", true) {
				@Override
				public void sendHtml(String from, String to, String subject, String html, String text) {
					lastText.set(text);
				}
			};
		}
	}

}
