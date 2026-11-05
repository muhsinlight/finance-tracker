package com.takuma.finance_tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
		"finance.auth.rate-limit.max-requests=2",
		"finance.auth.rate-limit.window-seconds=60"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthRateLimitClientIpTest {

	@LocalServerPort
	private int port;

	private final HttpClient httpClient = HttpClient.newHttpClient();

	@Test
	void clientsBehindProxyHaveSeparateLimits() throws Exception {
		assertEquals(401, login("203.0.113.10"));
		assertEquals(401, login("203.0.113.10"));
		assertEquals(429, login("203.0.113.10"));

		assertEquals(401, login("203.0.113.20"));
	}

	private int login(String clientIp) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
				.header("Content-Type", "application/json")
				.header("X-Forwarded-For", clientIp)
				.POST(HttpRequest.BodyPublishers.ofString(
						"{\"email\":\"ip@test.local\",\"password\":\"wrongpass1\"}"))
				.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
	}

}
