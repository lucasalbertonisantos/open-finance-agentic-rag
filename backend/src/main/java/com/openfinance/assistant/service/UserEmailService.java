package com.openfinance.assistant.service;

import java.time.LocalDate;

import com.openfinance.assistant.config.MailProperties;
import com.openfinance.assistant.config.UsageProperties;
import com.openfinance.assistant.config.UserProperties;
import com.openfinance.assistant.entity.AppUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Writes the emails sent to the users. The codes are pasted in a page of the site or in the
 * API, not opened as links, so an email scanner that opens links cannot confirm an action by
 * mistake.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserEmailService {

	private final EmailSender sender;

	private final MailProperties mail;

	private final UserProperties users;

	private final UsageProperties usage;

	/**
	 * Sends the code that confirms a registration, with the usage rules.
	 *
	 * @param user registered user
	 * @param token confirmation code
	 */
	public void sendActivation(AppUser user, String token) {
		sender.send(user.getEmail(), "Confirm your registration", """
				Hello %s,

				To confirm your registration, paste this code in %s/ativar within %d minutes:

				%s

				The page shows your password and logs you in. Store the password safely: it is shown \
				only once and cannot be recovered. If you lose it, ask for a new one in %s/nova-senha.

				Developers can send the code to POST /api/users/activation instead.

				Usage rules:
				- Up to %d questions to the assistant per month. When more than one user calls from the \
				same IP address, that address has up to %d questions per month in total.
				- Up to %d calls per month to the other APIs.
				- Only successful calls are counted.
				- The counters renew on the first day of every month (UTC).
				- You can change your name and date of birth. The email cannot be changed: to use \
				another email, register it as a new user.
				- If you delete your account, it is kept for %d days. Registering again in this time \
				restores it with the new data; after that it is deleted for good.

				If you did not ask for this registration, ignore this email.
				""".formatted(user.getName(), site(), users.tokenValidity().toMinutes(), token, site(),
				usage.queryLimit(), usage.sharedIpQueryLimit(), usage.otherLimit(),
				users.retentionAfterDeletion().toDays()));
	}

	/**
	 * Sends the code that confirms a new password.
	 *
	 * @param user user that asked for it
	 * @param token confirmation code
	 */
	public void sendPasswordReset(AppUser user, String token) {
		sender.send(user.getEmail(), "New password requested", """
				Hello %s,

				Someone asked for a new password for your account. To confirm, paste this code in \
				%s/nova-senha, under "I already have a code" ("Já tenho um código" in Portuguese), \
				within %d minutes:

				%s

				Developers can send it to POST /api/users/password-reset/confirmation instead.

				If it was not you, ignore this email: your current password remains valid until the \
				code is confirmed.
				""".formatted(user.getName(), site(), users.tokenValidity().toMinutes(), token));
	}

	/**
	 * Gives the address of the site without a final slash.
	 *
	 * @return the address of the site
	 */
	private String site() {
		String url = mail.siteUrl();
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}

	/**
	 * Sends the code that confirms the deletion of an account.
	 *
	 * @param user user that asked for it
	 * @param token confirmation code
	 */
	public void sendDeletionConfirmation(AppUser user, String token) {
		sender.send(user.getEmail(), "Confirm the deletion of your account", """
				Hello %s,

				You asked to delete your account. To confirm, send this code to \
				POST /api/users/deletion/confirmation within %d minutes:

				%s

				The account is kept for %d days: registering again in this time restores it. After \
				that, it is deleted for good. If it was not you, ignore this email.
				""".formatted(user.getName(), users.tokenValidity().toMinutes(), token,
				users.retentionAfterDeletion().toDays()));
	}

	/**
	 * Tells the administrator that the service reached its monthly limit of questions. Without
	 * an administrator email, it is only logged.
	 *
	 * @param limit limit of questions of the service
	 * @param renewsOn day the limit renews
	 */
	public void sendServiceLimitReached(int limit, LocalDate renewsOn) {
		if (users.adminEmail().isBlank()) {
			log.warn("The service reached {} questions this month, but no administrator email is configured", limit);
			return;
		}
		sender.send(AppUser.normalizeEmail(users.adminEmail()), "Monthly limit of questions reached", """
				The service reached its limit of %d questions this month. Questions are blocked for \
				everyone until %s.

				To release them until the end of the month, call PUT /api/admin/query-capacity/release \
				with {"release": "ADMIN"} for administrators only, or {"release": "ALL"} for everyone. \
				{"release": "NONE"} blocks them again.
				""".formatted(limit, renewsOn));
	}

	/**
	 * Tells that an account was deleted.
	 *
	 * @param user deleted user
	 * @param purgeOn day the account is deleted for good
	 */
	public void sendDeletionDone(AppUser user, LocalDate purgeOn) {
		sender.send(user.getEmail(), "Your account was deleted", """
				Hello %s,

				Your account was deleted. It will be deleted for good on %s, unless you register \
				again before that.
				""".formatted(user.getName(), purgeOn));
	}

}
