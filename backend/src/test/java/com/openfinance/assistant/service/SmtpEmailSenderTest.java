package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Properties;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.openfinance.assistant.config.MailProperties;
import com.openfinance.assistant.exception.EmailDeliveryException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/**
 * Tests of {@link SmtpEmailSender} against GreenMail, an SMTP server that runs inside the test:
 * the email goes through SMTP for real, but never leaves the machine.
 */
class SmtpEmailSenderTest {

	private static final MailProperties PROPERTIES = new MailProperties("smtp", "noreply@example.com",
			"Open Finance Agentic RAG", "https://example.com");

	private final GreenMail server = new GreenMail(ServerSetupTest.SMTP);

	/**
	 * Starts the mail server.
	 */
	@BeforeEach
	void startServer() {
		server.start();
	}

	/**
	 * Stops the mail server.
	 */
	@AfterEach
	void stopServer() {
		server.stop();
	}

	/**
	 * Checks the email received: sender with name, recipient, subject and body in UTF-8, plain
	 * text, marked as automatic.
	 */
	@Test
	void sendsAPlainTextEmailInUtf8() throws Exception {
		new SmtpEmailSender(sender(server.getSmtp().getPort()), PROPERTIES).send("ana@example.com",
				"Confirmação do cadastro", "Olá, Ana! Seu código é ABC-123.");

		MimeMessage[] received = server.getReceivedMessages();
		assertThat(received).hasSize(1);
		MimeMessage message = received[0];
		InternetAddress from = (InternetAddress) message.getFrom()[0];
		assertThat(from.getAddress()).isEqualTo("noreply@example.com");
		assertThat(from.getPersonal()).isEqualTo("Open Finance Agentic RAG");
		assertThat(message.getAllRecipients()).extracting(Object::toString).containsExactly("ana@example.com");
		assertThat(message.getSubject()).isEqualTo("Confirmação do cadastro");
		assertThat(message.getContentType()).contains("text/plain").containsIgnoringCase("UTF-8");
		assertThat(message.getContent()).isEqualTo("Olá, Ana! Seu código é ABC-123.");
		assertThat(message.getHeader(SmtpEmailSender.AUTO_SUBMITTED)).containsExactly("auto-generated");
	}

	/**
	 * Checks that a server that cannot be reached becomes an error that undoes the action.
	 */
	@Test
	void failsWhenTheServerCannotBeReached() {
		int closedPort = server.getSmtp().getPort();
		server.stop();
		SmtpEmailSender sender = new SmtpEmailSender(sender(closedPort), PROPERTIES);

		assertThatThrownBy(() -> sender.send("ana@example.com", "Subject", "Body"))
			.isInstanceOf(EmailDeliveryException.class)
			.hasMessage("The email could not be sent; try again later");
	}

	/**
	 * Checks that the application does not start to send emails without a sender address.
	 */
	@Test
	void requiresTheSenderAddress() {
		JavaMailSenderImpl mailSender = sender(server.getSmtp().getPort());

		assertThatThrownBy(() -> new SmtpEmailSender(mailSender, new MailProperties("smtp", " ", "Name", "https://example.com")))
			.isInstanceOf(IllegalStateException.class)
			.hasMessage("openfinance.mail.from is required to send emails");
		assertThatThrownBy(() -> new SmtpEmailSender(mailSender, new MailProperties("smtp", null, "Name", "https://example.com")))
			.isInstanceOf(IllegalStateException.class);
	}

	/**
	 * Creates a client of the test mail server, without TLS.
	 *
	 * @param port port of the server
	 * @return the client
	 */
	private static JavaMailSenderImpl sender(int port) {
		JavaMailSenderImpl sender = new JavaMailSenderImpl();
		sender.setHost("127.0.0.1");
		sender.setPort(port);
		sender.setDefaultEncoding("UTF-8");
		Properties properties = new Properties();
		properties.put("mail.smtp.connectiontimeout", "2000");
		properties.put("mail.smtp.timeout", "2000");
		sender.setJavaMailProperties(properties);
		return sender;
	}

}
