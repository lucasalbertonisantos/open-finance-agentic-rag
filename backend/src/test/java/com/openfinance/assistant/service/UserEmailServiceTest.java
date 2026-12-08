package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Duration;
import java.time.LocalDate;

import com.openfinance.assistant.UserFixtures;
import com.openfinance.assistant.config.MailProperties;
import com.openfinance.assistant.config.UsageProperties;
import com.openfinance.assistant.config.UserProperties;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UserStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Unit tests for {@link UserEmailService} and {@link LogEmailSender}.
 */
class UserEmailServiceTest {

	/** A site address with a final slash, which the emails remove. */
	private static final MailProperties SITE = new MailProperties("log", "noreply@example.com", "Name",
			"https://rag.example.com/");

	private final EmailSender sender = mock(EmailSender.class);

	private final UserEmailService emails = new UserEmailService(sender, SITE,
			new UserProperties(Duration.ofMinutes(30), 18, 3, 10, Duration.ofDays(30), ""),
			new UsageProperties(30, 60, 100, 1500));

	private final AppUser user = UserFixtures.user(UserStatus.PENDING);

	/**
	 * Checks that the registration email has the code, its validity and every usage rule.
	 */
	@Test
	void explainsTheRulesInTheRegistrationEmail() {
		emails.sendActivation(user, "CODE-123");

		assertThat(body("Confirm your registration")).contains("Hello Ana", "CODE-123", "within 30 minutes",
				"paste this code in https://rag.example.com/ativar", "https://rag.example.com/nova-senha",
				"POST /api/users/activation",
				"Up to 30 questions", "up to 60 questions per month in total", "Up to 100 calls",
				"Only successful calls", "first day of every month (UTC)", "email cannot be changed",
				"kept for 30 days", "cannot be recovered");
	}

	/**
	 * Checks that the new password email tells that the current password remains valid.
	 */
	@Test
	void warnsThatThePasswordRemainsValid() {
		emails.sendPasswordReset(user, "CODE-456");

		assertThat(body("New password requested")).contains("CODE-456", "within 30 minutes", "If it was not you",
				"https://rag.example.com/nova-senha", "I already have a code", "Já tenho um código",
				"POST /api/users/password-reset/confirmation",
				"current password remains valid");
	}

	/**
	 * Checks the emails of the deletion.
	 */
	@Test
	void explainsTheDeletion() {
		emails.sendDeletionConfirmation(user, "CODE-789");
		assertThat(body("Confirm the deletion of your account")).contains("CODE-789", "kept for 30 days");

		emails.sendDeletionDone(user, LocalDate.of(2027, 1, 1));
		assertThat(body("Your account was deleted")).contains("2027-01-01");
	}

	/**
	 * Checks that the administrator is told how to release the questions, and that nothing is
	 * sent without an administrator email.
	 */
	@Test
	void tellsTheAdministratorThatTheServiceLimitWasReached() {
		new UserEmailService(sender, SITE, new UserProperties(Duration.ofMinutes(30), 18, 3, 10, Duration.ofDays(30), ""),
				new UsageProperties(30, 60, 100, 1500))
			.sendServiceLimitReached(1500, LocalDate.of(2027, 1, 1));
		verifyNoInteractions(sender);

		new UserEmailService(sender, SITE,
				new UserProperties(Duration.ofMinutes(30), 18, 3, 10, Duration.ofDays(30), "Admin@Example.com"),
				new UsageProperties(30, 60, 100, 1500))
			.sendServiceLimitReached(1500, LocalDate.of(2027, 1, 1));
		ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
		verify(sender).send(eq("admin@example.com"), eq("Monthly limit of questions reached"), body.capture());
		assertThat(body.getValue()).contains("limit of 1500 questions", "until 2027-01-01",
				"PUT /api/admin/query-capacity/release", "\"ADMIN\"", "\"ALL\"", "\"NONE\"");
	}

	/**
	 * Checks that the development sender only writes to the log.
	 */
	@Test
	void logsTheEmails() {
		new LogEmailSender().send("ana@example.com", "Subject", "Body");
	}

	/**
	 * Gets the body of the email sent with a subject.
	 *
	 * @param subject subject of the email
	 * @return the body
	 */
	private String body(String subject) {
		ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
		verify(sender).send(eq("ana@example.com"), eq(subject), body.capture());
		return body.getValue();
	}

}
