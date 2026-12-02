package com.openfinance.assistant.service;

/**
 * Sends emails. The provider is chosen later; until then {@link LogEmailSender} writes them to
 * the log.
 */
public interface EmailSender {

	/**
	 * Sends a plain text email.
	 *
	 * @param to recipient
	 * @param subject subject
	 * @param body text of the email
	 */
	void send(String to, String subject, String body);

}
