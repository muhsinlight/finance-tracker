package com.takuma.finance_tracker.mail;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ResendEmailClient {

	private final RestClient restClient;
	private final String apiKey;
	private final boolean mailEnabled;

	public ResendEmailClient(@Value("${finance.resend.api-key:}") String apiKey,
			@Value("${finance.mail.enabled:false}") boolean mailEnabled) {
		this.apiKey = apiKey;
		this.mailEnabled = mailEnabled;
		this.restClient = RestClient.builder().baseUrl("https://api.resend.com").build();
	}

	public void sendHtml(String from, String to, String subject, String html, String text) {
		if (!mailEnabled) {
			return;
		}
		if (apiKey == null || apiKey.isBlank()) {
			throw new IllegalStateException(
					"RESEND_API_KEY missing. Set RESEND_API_KEY in .env when MAIL_ENABLED=true.");
		}
		restClient.post()
				.uri("/emails")
				.header("Authorization", "Bearer " + apiKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(new ResendSendRequest(from, List.of(to), subject, html, text))
				.retrieve()
				.toBodilessEntity();
	}

	private record ResendSendRequest(String from, List<String> to, String subject, String html, String text) {
	}

}
