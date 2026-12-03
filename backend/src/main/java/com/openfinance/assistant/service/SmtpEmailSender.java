package com.openfinance.assistant.service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

import com.openfinance.assistant.config.MailProperties;
import com.openfinance.assistant.exception.EmailDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Sends the emails through a mail server with SMTP, such as the mailbox of the domain at
 * Hostinger. The messages are plain text in UTF-8, always from the same sender and marked as
 * automatic, which helps them reach the inbox.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "openfinance.mail.provider", havingValue = "smtp")
public class SmtpEmailSender implements EmailSender {

	/** Header of automatic messages (RFC 3834), so mail servers do not answer them. */
	static final String AUTO_SUBMITTED = "Auto-Submitted";

	private final JavaMailSender mailSender;

	private final MailProperties properties;

	/**
	 * Creates the sender.
	 *
	 * @param mailSender client of the mail server, configured by {@code spring.mail}
	 * @param properties settings of the emails
	 * @throws IllegalStateException if the sender address is missing
	 */
	public SmtpEmailSender(JavaMailSender mailSender, MailProperties properties) {
		if (properties.from() == null || properties.from().isBlank()) {
			throw new IllegalStateException("openfinance.mail.from is required to send emails");
		}
		this.mailSender = mailSender;
		this.properties = properties;
	}

	/**
	 * Sends a plain text email.
	 *
	 * @param to recipient
	 * @param subject subject
	 * @param body text of the email
	 * @throws EmailDeliveryException if the mail server refused or could not be reached
	 */
	@Override
	public void send(String to, String subject, String body) {
		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
			helper.setFrom(properties.from(), properties.fromName());
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(body, false);
			message.setHeader(AUTO_SUBMITTED, "auto-generated");
			mailSender.send(message);
		}
		catch (MailException | MessagingException | UnsupportedEncodingException ex) {
			log.error("Could not send the email \"{}\"", subject, ex);
			throw new EmailDeliveryException("The email could not be sent; try again later", ex);
		}
	}

}
