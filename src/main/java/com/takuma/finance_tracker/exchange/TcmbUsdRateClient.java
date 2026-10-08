package com.takuma.finance_tracker.exchange;

import java.time.Duration;
import java.time.Instant;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.takuma.finance_tracker.exception.ExchangeRateUnavailableException;

@Component
public class TcmbUsdRateClient {

	private static final String TODAY_XML = "https://www.tcmb.gov.tr/kurlar/today.xml";

	private final RestClient restClient;

	public TcmbUsdRateClient() {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(5));
		requestFactory.setReadTimeout(Duration.ofSeconds(5));
		this.restClient = RestClient.builder()
				.baseUrl(TODAY_XML)
				.requestFactory(requestFactory)
				.build();
	}

	public TcmbUsdBulletin fetch(Instant fetchedAt) {
		try {
			String xml = restClient.get()
					.header("User-Agent", "finance-tracker")
					.retrieve()
					.body(String.class);
			return TcmbUsdBulletin.parse(xml, fetchedAt);
		}
		catch (RestClientException unavailable) {
			throw new ExchangeRateUnavailableException();
		}
	}

}
