package com.takuma.finance_tracker.service.support;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.takuma.finance_tracker.core.Money;
import com.takuma.finance_tracker.dto.ReceiptReadResponse;

public final class ReceiptText {

	private static final Pattern MONEY = Pattern
			.compile("(?<!\\d)(\\d{1,3}(?:\\.\\d{3})+|\\d+)\\s*[,.]\\s*(\\d{2})(?!\\d)");
	private static final Pattern US_MONEY = Pattern.compile("(?<!\\d)(\\d{1,3}(?:,\\d{3})+)\\.(\\d{2})(?!\\d)");
	private static final Pattern DATE = Pattern.compile("(\\d{1,2})\\s*[./:,-]\\s*(\\d{1,2})\\s*[./:,-]\\s*(20\\d{2})");

	private ReceiptText() {
	}

	public static ReceiptReadResponse parse(String text) {
		String merchant = null;
		LocalDate occurredOn = null;
		BigDecimal amount = null;
		String[] lines = text.split("\\R");
		for (String line : lines) {
			String trimmed = line.trim();
			if (merchant == null && letterCount(trimmed) >= 4 && !DATE.matcher(trimmed).find()) {
				merchant = trimmed.length() > 80 ? trimmed.substring(0, 80).trim() : trimmed;
			}
			if (occurredOn == null) {
				occurredOn = date(trimmed);
			}
		}
		for (int i = lines.length - 1; i >= 0; i--) {
			if (!totalLine(fold(lines[i]))) {
				continue;
			}
			BigDecimal found = money(lines[i]);
			if (found == null && i + 1 < lines.length) {
				found = money(lines[i + 1]);
			}
			if (found != null) {
				amount = found;
				break;
			}
		}
		if (amount == null) {
			for (int i = lines.length - 1; i >= 0; i--) {
				BigDecimal found = money(lines[i]);
				if (found != null) {
					amount = found;
					break;
				}
			}
		}
		String shown = text.trim();
		if (shown.length() > 2000) {
			shown = shown.substring(0, 2000);
		}
		return new ReceiptReadResponse(merchant, occurredOn, amount, shown);
	}

	private static LocalDate date(String line) {
		Matcher matcher = DATE.matcher(line);
		if (!matcher.find()) {
			return null;
		}
		int day = Integer.parseInt(matcher.group(1));
		int month = Integer.parseInt(matcher.group(2));
		int year = Integer.parseInt(matcher.group(3));
		try {
			return LocalDate.of(year, month, day);
		} catch (DateTimeException exception) {
			return null;
		}
	}

	private static boolean totalLine(String folded) {
		if (folded.contains("KDV") || folded.contains("BIRIM") || folded.contains("LITRE")
				|| folded.contains("MATRAH") || folded.contains("INDIRIM")) {
			return false;
		}
		return folded.contains("GENEL TOPLAM") || folded.contains("TOPLAM") || folded.contains("TUTAR")
				|| folded.contains("TAHSIL") || folded.contains("ODENECEK");
	}

	private static BigDecimal money(String line) {
		String withoutDate = DATE.matcher(line).replaceAll(" ");
		String turkishStyle = US_MONEY.matcher(withoutDate)
				.replaceAll(us -> us.group(1).replace(",", "") + "," + us.group(2));
		Matcher matcher = MONEY.matcher(turkishStyle);
		BigDecimal found = null;
		while (matcher.find()) {
			String whole = matcher.group(1).replace(".", "");
			BigDecimal value = new BigDecimal(whole + "." + matcher.group(2));
			if (value.compareTo(BigDecimal.ZERO) > 0) {
				found = Money.scale(value);
			}
		}
		return found;
	}

	private static int letterCount(String text) {
		int count = 0;
		for (int i = 0; i < text.length(); i++) {
			if (Character.isLetter(text.charAt(i))) {
				count++;
			}
		}
		return count;
	}

	private static String fold(String text) {
		return text.toUpperCase(Locale.forLanguageTag("tr"))
				.replace('İ', 'I')
				.replace('Ş', 'S')
				.replace('Ğ', 'G')
				.replace('Ü', 'U')
				.replace('Ö', 'O')
				.replace('Ç', 'C');
	}

}
