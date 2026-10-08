package com.takuma.finance_tracker.mail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;

public final class MailHtml {

	private MailHtml() {
	}

	public static String render(String fileName, Map<String, String> values) {
		String html = read(fileName);
		for (Map.Entry<String, String> entry : values.entrySet()) {
			html = html.replace("{{" + entry.getKey() + "}}", escape(entry.getValue()));
		}
		return html;
	}

	public static String insert(String html, String key, String rawHtml) {
		return html.replace("{{" + key + "}}", rawHtml == null ? "" : rawHtml);
	}

	private static String read(String fileName) {
		ClassPathResource resource = new ClassPathResource("mail/" + fileName);
		try (InputStream in = resource.getInputStream()) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		catch (IOException exception) {
			throw new IllegalStateException("Mail template missing: " + fileName, exception);
		}
	}

	private static String escape(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}

}
