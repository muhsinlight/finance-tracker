package com.takuma.finance_tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.takuma.finance_tracker.dto.ReceiptReadResponse;
import com.takuma.finance_tracker.service.support.ReceiptText;

class ReceiptTextTest {

	record Sample(String label, String text, String merchant, LocalDate occurredOn, String amount) {
	}

	static Stream<Sample> totals() {
		return Stream.of(
				new Sample("TOPLAM and dotted date", """
						MIGROS TICARET A.S.
						08.10.2026  19:05
						INDIRIM ONCESI  200,00
						KDV %10  5,22
						TOPLAM  57,50
						NAKIT  57,50
						""", "MIGROS TICARET A.S.", LocalDate.of(2026, 10, 8), "57.50"),
				new Sample("TUTAR and slash date", """
						OPET PETROL
						08/10/2026 19:22
						LITRE  32,450
						BIRIM FIYAT  44,90
						KDV  242,83
						TUTAR  1.457,00
						""", "OPET PETROL", LocalDate.of(2026, 10, 8), "1457.00"),
				new Sample("GENEL TOPLAM skips KDV", """
						SHELL
						07.10.2026
						KDV  148,46
						GENEL TOPLAM  890,75
						""", "SHELL", LocalDate.of(2026, 10, 7), "890.75"),
				new Sample("comma thousands and dot decimals", """
						DUTY FREE SHOP
						09.10.2026
						TOTAL TUTAR  1,234.56
						""", "DUTY FREE SHOP", LocalDate.of(2026, 10, 9), "1234.56"));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("totals")
	void readsMerchantDateAndTotal(Sample sample) {
		ReceiptReadResponse read = ReceiptText.parse(sample.text());
		assertEquals(sample.merchant(), read.getMerchant());
		assertEquals(sample.occurredOn(), read.getOccurredOn());
		assertEquals(0, new BigDecimal(sample.amount()).compareTo(read.getAmount()));
	}

	@Test
	void invalidMonthIsSkipped() {
		ReceiptReadResponse read = ReceiptText.parse("""
				MARKET
				08.18. 2026 19: 105
				TOPLAM
				57,50
				""");
		assertNull(read.getOccurredOn());
		assertEquals(0, new BigDecimal("57.50").compareTo(read.getAmount()));
	}

}
