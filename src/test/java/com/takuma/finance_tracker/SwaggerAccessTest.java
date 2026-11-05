package com.takuma.finance_tracker;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import com.takuma.finance_tracker.support.AuthTestSupport;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SwaggerAccessTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void anonymousCannotOpenSwagger() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Basic")));

		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/webjars/swagger-ui/swagger-ui.css"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Basic")));
	}

	@Test
	void registeredUserCannotOpenSwagger() throws Exception {
		AuthTestSupport.register(mockMvc, "member@test.local", "password12");

		mockMvc.perform(get("/v3/api-docs").with(httpBasic("member@test.local", "password12")))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCanOpenSwagger() throws Exception {
		mockMvc.perform(get("/v3/api-docs").with(httpBasic("owner@localhost", "seed-owner-pass1")))
				.andExpect(status().isOk());

		mockMvc.perform(get("/swagger-ui/index.html").with(httpBasic("owner@localhost", "seed-owner-pass1")))
				.andExpect(status().isOk());
	}

	@Test
	void apiStaysOnBearer() throws Exception {
		mockMvc.perform(get("/api/accounts"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE));
	}

}
