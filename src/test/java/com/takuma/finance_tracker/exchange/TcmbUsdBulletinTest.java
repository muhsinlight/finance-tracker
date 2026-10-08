package com.takuma.finance_tracker.exchange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.takuma.finance_tracker.exception.ExchangeRateUnavailableException;

class TcmbUsdBulletinTest {

	private static final Instant FETCHED_AT = Instant.parse("2026-10-08T07:00:00Z");

	@Test
	void readsUsdForexSellingAndBulletinDate() {
		TcmbUsdBulletin bulletin = TcmbUsdBulletin.parse(sample("41.2500", "41.3200"), FETCHED_AT);
		assertEquals(new BigDecimal("41.3200"), bulletin.tryPerUsd());
		assertEquals(LocalDate.of(2026, 10, 7), bulletin.bulletinDate());
		assertEquals(FETCHED_AT, bulletin.fetchedAt());
	}

	@Test
	void dividesSellingByUnit() {
		String xml = """
				<Tarih_Date Date="10/07/2026">
				  <Currency CurrencyCode="USD">
				    <Unit>2</Unit>
				    <ForexSelling>82.0000</ForexSelling>
				  </Currency>
				</Tarih_Date>
				""";
		TcmbUsdBulletin bulletin = TcmbUsdBulletin.parse(xml, FETCHED_AT);
		assertEquals(new BigDecimal("41.0000"), bulletin.tryPerUsd());
	}

	@Test
	void missingUsdIsUnavailable() {
		String xml = """
				<Tarih_Date Date="10/07/2026">
				  <Currency CurrencyCode="EUR">
				    <Unit>1</Unit>
				    <ForexSelling>45.0000</ForexSelling>
				  </Currency>
				</Tarih_Date>
				""";
		assertThrows(ExchangeRateUnavailableException.class, () -> TcmbUsdBulletin.parse(xml, FETCHED_AT));
	}

	private String sample(String buying, String selling) {
		return """
				<Tarih_Date Tarih="07.10.2026" Date="10/07/2026">
				  <Currency CurrencyCode="EUR">
				    <Unit>1</Unit>
				    <ForexBuying>44.0000</ForexBuying>
				    <ForexSelling>44.1000</ForexSelling>
				  </Currency>
				  <Currency CurrencyCode="USD">
				    <Unit>1</Unit>
				    <ForexBuying>%s</ForexBuying>
				    <ForexSelling>%s</ForexSelling>
				  </Currency>
				</Tarih_Date>
				""".formatted(buying, selling);
	}

}
