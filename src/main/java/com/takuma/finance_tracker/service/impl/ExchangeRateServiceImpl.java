package com.takuma.finance_tracker.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.takuma.finance_tracker.dto.UsdRateResponse;
import com.takuma.finance_tracker.exception.ExchangeRateUnavailableException;
import com.takuma.finance_tracker.exchange.TcmbUsdBulletin;
import com.takuma.finance_tracker.exchange.TcmbUsdRateClient;
import com.takuma.finance_tracker.service.ExchangeRateService;

@Service
public class ExchangeRateServiceImpl implements ExchangeRateService {

	private final TcmbUsdRateClient tcmbUsdRateClient;
	private final Clock clock;
	private final Duration cacheFor;
	private TcmbUsdBulletin cached;

	public ExchangeRateServiceImpl(TcmbUsdRateClient tcmbUsdRateClient, Clock clock,
			@Value("${finance.exchange.cache-hours:6}") long cacheHours) {
		this.tcmbUsdRateClient = tcmbUsdRateClient;
		this.clock = clock;
		this.cacheFor = Duration.ofHours(cacheHours);
	}

	@Override
	public UsdRateResponse current() {
		TcmbUsdBulletin bulletin = load();
		return new UsdRateResponse(bulletin.tryPerUsd(), bulletin.bulletinDate(), "TCMB");
	}

	private TcmbUsdBulletin load() {
		Instant now = clock.instant();
		TcmbUsdBulletin current = cached;
		if (fresh(current, now)) {
			return current;
		}
		synchronized (this) {
			if (fresh(cached, now)) {
				return cached;
			}
			try {
				TcmbUsdBulletin fetched = tcmbUsdRateClient.fetch(now);
				cached = fetched;
				return fetched;
			}
			catch (ExchangeRateUnavailableException unavailable) {
				if (cached != null) {
					return cached;
				}
				throw unavailable;
			}
		}
	}

	private boolean fresh(TcmbUsdBulletin bulletin, Instant now) {
		return bulletin != null && now.isBefore(bulletin.fetchedAt().plus(cacheFor));
	}

}
