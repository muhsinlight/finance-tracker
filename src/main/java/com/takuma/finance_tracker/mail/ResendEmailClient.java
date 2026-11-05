package com.takuma.finance_tracker.mail;

import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.takuma.finance_tracker.exception.MailUnavailableException;

@Component
public class ResendEmailClient {

	private static final Logger log = LoggerFactory.getLogger(ResendEmailClient.class);

	private final RestClient restClient;
	private final String apiKey;
	private final boolean mailEnabled;

	public ResendEmailClient(@Value("${finance.resend.api-key:}") String apiKey,
			@Value("${finance.mail.enabled:false}") boolean mailEnabled) {
		this.apiKey = apiKey;
		this.mailEnabled = mailEnabled;
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(5));
		requestFactory.setReadTimeout(Duration.ofSeconds(10));
		this.restClient = RestClient.builder()
				.baseUrl("https://api.resend.com")
				.requestFactory(requestFactory)
				.build();
	}

	public void sendHtml(String from, String to, String subject, String html, String text) {
		if (!mailEnabled) {
			return;
		}
		if (apiKey == null || apiKey.isBlank()) {
			log.warn("RESEND_API_KEY missing. Set RESEND_API_KEY in .env when MAIL_ENABLED=true.");
			throw new MailUnavailableException();
		}
		try {
			restClient.post()
					.uri("/emails")
					.header("Authorization", "Bearer " + apiKey)
					.contentType(MediaType.APPLICATION_JSON)
					.body(new ResendSendRequest(from, List.of(to), subject, html, text))
					.retrieve()
					.toBodilessEntity();
		}
		catch (RestClientException exception) {
			log.warn("Resend request failed", exception);
			throw new MailUnavailableException();
		}
	}

	private record ResendSendRequest(String from, List<String> to, String subject, String html, String text) {
	}

}
