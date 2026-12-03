package com.openfinance.assistant.service;

/**
 * Sends emails. {@code openfinance.mail.provider} chooses the implementation: {@link SmtpEmailSender}
 * sends them through a mail server, {@link LogEmailSender} only writes them to the log.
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
