package com.takuma.finance_tracker.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.dto.MonthlySummaryLineResponse;
import com.takuma.finance_tracker.dto.MonthlySummaryResponse;

@Component
public class MonthlySummaryMailSender {

	private final ResendEmailClient resendEmailClient;
	private final String fromAddress;
	private final boolean mailEnabled;

	public MonthlySummaryMailSender(ResendEmailClient resendEmailClient,
			@Value("${finance.mail.from}") String fromAddress,
			@Value("${finance.mail.enabled:false}") boolean mailEnabled) {
		this.resendEmailClient = resendEmailClient;
		this.fromAddress = fromAddress;
		this.mailEnabled = mailEnabled;
	}

	public boolean isEnabled() {
		return mailEnabled;
	}

	public void send(String toEmail, MonthlySummaryResponse summary) {
		String subject = "Finance tracker — " + summary.getYear() + "-" + padMonth(summary.getMonth()) + " ozeti";
		String html = MonthlySummaryHtmlTemplate.render(summary);
		resendEmailClient.sendHtml(fromAddress, toEmail, subject, html, buildPlainText(summary));
	}

	private String buildPlainText(MonthlySummaryResponse summary) {
		StringBuilder body = new StringBuilder();
		body.append("Aylik ozet (").append(summary.getYear()).append("-").append(padMonth(summary.getMonth()))
				.append(")\n\n");
		body.append("Toplam gelir: ").append(summary.getTotalIncome()).append(" TRY\n");
		body.append("Toplam gider: ").append(summary.getTotalExpense()).append(" TRY\n");
		body.append("Net: ").append(summary.getNetAmount()).append(" TRY\n\n");
		body.append("Kategori kirilimi:\n");
		for (MonthlySummaryLineResponse line : summary.getLines()) {
			body.append("- ").append(line.getCategoryName()).append(" (").append(line.getKind()).append("): ")
					.append(line.getTotalAmount()).append(" TRY\n");
		}
		return body.toString();
	}

	private String padMonth(int month) {
		return month < 10 ? "0" + month : Integer.toString(month);
	}

}
