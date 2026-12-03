package com.openfinance.assistant.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Writes the emails to the log instead of sending them, for development while no provider is
 * chosen. The log then has valid tokens, so it must not be used in production.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "openfinance.mail.provider", havingValue = "log", matchIfMissing = true)
public class LogEmailSender implements EmailSender {

	/**
	 * Writes the email to the log.
	 *
	 * @param to recipient
	 * @param subject subject
	 * @param body text of the email
	 */
	@Override
	public void send(String to, String subject, String body) {
		log.info("Email to {}: {}\n{}", to, subject, body);
	}

}
