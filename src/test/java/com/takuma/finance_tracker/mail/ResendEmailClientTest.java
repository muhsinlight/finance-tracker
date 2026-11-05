package com.takuma.finance_tracker.mail;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.takuma.finance_tracker.exception.MailUnavailableException;

class ResendEmailClientTest {

	@Test
	void missingApiKeyIsMailUnavailable() {
		ResendEmailClient client = new ResendEmailClient("", true);

		assertThrows(MailUnavailableException.class,
				() -> client.sendHtml("from@test.local", "to@test.local", "Subject", "<p>Hi</p>", "Hi"));
	}

	@Test
	void disabledMailSendsNothing() {
		ResendEmailClient client = new ResendEmailClient("", false);

		assertDoesNotThrow(() -> client.sendHtml("from@test.local", "to@test.local", "Subject", "<p>Hi</p>", "Hi"));
	}

}
