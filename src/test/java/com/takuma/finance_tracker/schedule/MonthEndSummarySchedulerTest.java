package com.takuma.finance_tracker.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.takuma.finance_tracker.dto.MonthlySummaryResponse;
import com.takuma.finance_tracker.service.MonthlySummaryService;

class MonthEndSummarySchedulerTest {

	private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");

	@Test
	void closesThePreviousMonth() {
		assertEquals(YearMonth.of(2026, 2), closedMonthAt("2026-02-28T21:05:00Z"));
	}

	@Test
	void januaryClosesDecemberOfLastYear() {
		assertEquals(YearMonth.of(2026, 12), closedMonthAt("2026-12-31T21:05:00Z"));
	}

	private YearMonth closedMonthAt(String instant) {
		RecordingService service = new RecordingService();
		Clock clock = Clock.fixed(Instant.parse(instant), ISTANBUL);
		new MonthEndSummaryScheduler(service, clock).closePreviousMonth();
		return service.closed;
	}

	private static final class RecordingService implements MonthlySummaryService {

		private YearMonth closed;

		@Override
		public List<MonthlySummaryResponse> list() {
			return List.of();
		}

		@Override
		public MonthlySummaryResponse current() {
			return null;
		}

		@Override
		public MonthlySummaryResponse get(int year, int month) {
			return null;
		}

		@Override
		public void closeMonthForAllUsers(YearMonth month) {
			this.closed = month;
		}
	}

}
