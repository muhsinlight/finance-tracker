package com.takuma.finance_tracker.exchange;

import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.takuma.finance_tracker.exception.ExchangeRateUnavailableException;

public final class TcmbUsdBulletin {

	private static final DateTimeFormatter BULLETIN_DATE = DateTimeFormatter.ofPattern("MM/dd/yyyy");
	private static final int RATE_SCALE = 4;

	private final BigDecimal tryPerUsd;
	private final LocalDate bulletinDate;
	private final Instant fetchedAt;

	private TcmbUsdBulletin(BigDecimal tryPerUsd, LocalDate bulletinDate, Instant fetchedAt) {
		this.tryPerUsd = tryPerUsd;
		this.bulletinDate = bulletinDate;
		this.fetchedAt = fetchedAt;
	}

	public static TcmbUsdBulletin parse(String xml, Instant fetchedAt) {
		if (xml == null || xml.isBlank() || fetchedAt == null) {
			throw new ExchangeRateUnavailableException();
		}
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
			Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
			Element root = document.getDocumentElement();
			LocalDate bulletinDate = LocalDate.parse(root.getAttribute("Date"), BULLETIN_DATE);
			NodeList currencies = root.getElementsByTagName("Currency");
			for (int i = 0; i < currencies.getLength(); i++) {
				Element currency = (Element) currencies.item(i);
				if (!"USD".equals(currency.getAttribute("CurrencyCode"))) {
					continue;
				}
				BigDecimal unit = decimal(text(currency, "Unit"));
				BigDecimal selling = decimal(text(currency, "ForexSelling"));
				if (unit.compareTo(BigDecimal.ZERO) <= 0 || selling.compareTo(BigDecimal.ZERO) <= 0) {
					throw new ExchangeRateUnavailableException();
				}
				BigDecimal tryPerUsd = selling.divide(unit, RATE_SCALE, RoundingMode.HALF_UP);
				return new TcmbUsdBulletin(tryPerUsd, bulletinDate, fetchedAt);
			}
		}
		catch (ExchangeRateUnavailableException unavailable) {
			throw unavailable;
		}
		catch (RuntimeException invalid) {
			throw new ExchangeRateUnavailableException();
		}
		catch (Exception invalid) {
			throw new ExchangeRateUnavailableException();
		}
		throw new ExchangeRateUnavailableException();
	}

	public BigDecimal tryPerUsd() {
		return tryPerUsd;
	}

	public LocalDate bulletinDate() {
		return bulletinDate;
	}

	public Instant fetchedAt() {
		return fetchedAt;
	}

	private static String text(Element parent, String tag) {
		NodeList nodes = parent.getElementsByTagName(tag);
		if (nodes.getLength() == 0 || nodes.item(0).getTextContent() == null) {
			return "";
		}
		return nodes.item(0).getTextContent().trim();
	}

	private static BigDecimal decimal(String raw) {
		if (raw == null || raw.isBlank()) {
			throw new ExchangeRateUnavailableException();
		}
		return new BigDecimal(raw);
	}

}
