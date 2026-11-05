package com.takuma.finance_tracker.mail;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.exception.MailUnavailableException;

@Component
public class PasswordChangeMailSender {

	private final ResendEmailClient resendEmailClient;
	private final String fromAddress;
	private final int ttlMinutes;
	private final boolean mailEnabled;

	public PasswordChangeMailSender(ResendEmailClient resendEmailClient,
			@Value("${finance.mail.from}") String fromAddress,
			@Value("${finance.password-code.ttl-minutes:10}") int ttlMinutes,
			@Value("${finance.mail.enabled:false}") boolean mailEnabled) {
		this.resendEmailClient = resendEmailClient;
		this.fromAddress = fromAddress;
		this.ttlMinutes = ttlMinutes;
		this.mailEnabled = mailEnabled;
	}

	public void ensureEnabled() {
		if (!mailEnabled) {
			throw new MailUnavailableException();
		}
	}

	public void send(String toEmail, String code) {
		ensureEnabled();
		String subject = "Finance tracker — sifre degistirme kodu";
		String text = "Sifre degistirme kodun: " + code + "\nKod " + ttlMinutes + " dakika gecerlidir.";
		String html = MailHtml.render("password-change.html", Map.of(
				"ttlMinutes", Integer.toString(ttlMinutes),
				"code", code));
		resendEmailClient.sendHtml(fromAddress, toEmail, subject, html, text);
	}

}
