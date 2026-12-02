package com.openfinance.assistant.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import com.openfinance.assistant.config.UserProperties;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.TokenPurpose;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.entity.UserToken;
import com.openfinance.assistant.exception.InvalidCredentialsException;
import com.openfinance.assistant.exception.InvalidTokenException;
import com.openfinance.assistant.exception.InvalidUserDataException;
import com.openfinance.assistant.exception.TooManyRequestsException;
import com.openfinance.assistant.repository.AppUserRepository;
import com.openfinance.assistant.repository.RefreshTokenRepository;
import com.openfinance.assistant.repository.UserTokenRepository;
import com.openfinance.assistant.utils.PasswordGeneratorUtils;
import com.openfinance.assistant.utils.SecureTokenUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Life cycle of the user accounts: registration, confirmation, new password, profile and
 * deletion. Each sensitive action is confirmed by a single-use code sent by email. The answers
 * of the public requests do not tell whether an email is registered.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAccountService {

	private static final Duration THROTTLE_WINDOW = Duration.ofHours(1);

	private final AppUserRepository users;

	private final UserTokenRepository tokens;

	private final RefreshTokenRepository refreshTokens;

	private final PasswordEncoder passwordEncoder;

	private final SecureTokenUtils secureTokens;

	private final PasswordGeneratorUtils passwordGenerator;

	private final UserEmailService emails;

	private final UserProperties properties;

	private final Clock clock;

	/**
	 * Registers a user and sends the confirmation code. A new email creates a pending user; a
	 * pending one receives a new code; an active one is ignored; a deleted one becomes pending
	 * again with the new data, keeping the original registration day.
	 *
	 * @param email email of the user
	 * @param name name of the user
	 * @param birthDate date of birth
	 * @param ip IP of the request
	 * @throws InvalidUserDataException if the user is under the minimum age
	 * @throws TooManyRequestsException if the IP asked for too many codes
	 */
	@Transactional
	public void register(String email, String name, LocalDate birthDate, String ip) {
		checkAge(birthDate);
		checkIpThrottle(ip);
		Optional<AppUser> found = users.findByEmail(AppUser.normalizeEmail(email));
		if (found.isEmpty()) {
			AppUser user = users.save(new AppUser(email, name.trim(), birthDate));
			emails.sendActivation(user, issueToken(user, TokenPurpose.ACTIVATION, ip), today());
			return;
		}
		AppUser user = found.get();
		if (user.getStatus() == UserStatus.ACTIVE) {
			log.info("Registration ignored: user {} is already active", user.getId());
			return;
		}
		if (emailThrottled(user)) {
			return;
		}
		user.setName(name.trim());
		user.setBirthDate(birthDate);
		user.setStatus(UserStatus.PENDING);
		emails.sendActivation(user, issueToken(user, TokenPurpose.ACTIVATION, ip),
				LocalDate.ofInstant(user.getCreatedAt(), ZoneOffset.UTC));
	}

	/**
	 * Confirms a registration and generates the password. The configured administrator email
	 * receives the administrator role.
	 *
	 * @param token code sent by email
	 * @return the password, which is not stored and cannot be shown again
	 * @throws InvalidTokenException if the code is not valid
	 */
	@Transactional
	public String activate(String token) {
		AppUser user = useToken(token, TokenPurpose.ACTIVATION, UserStatus.PENDING);
		user.setStatus(UserStatus.ACTIVE);
		user.setDeletedAt(null);
		if (!properties.adminEmail().isBlank()
				&& user.getEmail().equals(AppUser.normalizeEmail(properties.adminEmail()))) {
			user.setRole(UserRole.ADMIN);
		}
		return newPassword(user);
	}

	/**
	 * Sends a code to confirm a new password, if the email belongs to an active user. The
	 * current password remains valid until the code is confirmed.
	 *
	 * @param email email of the user
	 * @param ip IP of the request
	 * @throws TooManyRequestsException if the IP asked for too many codes
	 */
	@Transactional
	public void requestPasswordReset(String email, String ip) {
		checkIpThrottle(ip);
		users.findByEmail(AppUser.normalizeEmail(email))
			.filter(user -> user.getStatus() == UserStatus.ACTIVE)
			.filter(user -> !emailThrottled(user))
			.ifPresent(user -> emails.sendPasswordReset(user, issueToken(user, TokenPurpose.PASSWORD_RESET, ip)));
	}

	/**
	 * Confirms a new password and ends every session of the user.
	 *
	 * @param token code sent by email
	 * @return the new password, which is not stored and cannot be shown again
	 * @throws InvalidTokenException if the code is not valid
	 */
	@Transactional
	public String confirmPasswordReset(String token) {
		AppUser user = useToken(token, TokenPurpose.PASSWORD_RESET, UserStatus.ACTIVE);
		refreshTokens.revokeAll(user, clock.instant());
		return newPassword(user);
	}

	/**
	 * Sends a code to confirm the deletion of an account.
	 *
	 * @param userId id of the user
	 * @param ip IP of the request
	 * @throws InvalidCredentialsException if the user is not active
	 * @throws TooManyRequestsException if the user asked for too many codes
	 */
	@Transactional
	public void requestDeletion(long userId, String ip) {
		AppUser user = activeUser(userId);
		if (emailThrottled(user)) {
			throw new TooManyRequestsException("Too many codes were sent to this email; try again later");
		}
		emails.sendDeletionConfirmation(user, issueToken(user, TokenPurpose.DELETION, ip));
	}

	/**
	 * Confirms the deletion of an account. The deletion is logical: the password is removed,
	 * every session ends and the account is removed for good after the retention period.
	 *
	 * @param token code sent by email
	 * @throws InvalidTokenException if the code is not valid
	 */
	@Transactional
	public void confirmDeletion(String token) {
		AppUser user = useToken(token, TokenPurpose.DELETION, UserStatus.ACTIVE);
		Instant now = clock.instant();
		user.setStatus(UserStatus.DELETED);
		user.setDeletedAt(now);
		user.setPasswordHash(null);
		refreshTokens.revokeAll(user, now);
		emails.sendDeletionDone(user,
				LocalDate.ofInstant(now.plus(properties.retentionAfterDeletion()), ZoneOffset.UTC));
	}

	/**
	 * Finds the profile of a user.
	 *
	 * @param userId id of the user
	 * @return the user
	 * @throws InvalidCredentialsException if the user is not active
	 */
	@Transactional(readOnly = true)
	public AppUser profile(long userId) {
		return activeUser(userId);
	}

	/**
	 * Changes the name and the date of birth. The email cannot be changed.
	 *
	 * @param userId id of the user
	 * @param name new name, or {@code null} to keep it
	 * @param birthDate new date of birth, or {@code null} to keep it
	 * @return the changed user
	 * @throws InvalidUserDataException if the name is blank or the user would be under age
	 * @throws InvalidCredentialsException if the user is not active
	 */
	@Transactional
	public AppUser updateProfile(long userId, String name, LocalDate birthDate) {
		AppUser user = activeUser(userId);
		if (name != null) {
			if (name.isBlank()) {
				throw new InvalidUserDataException("The name cannot be blank");
			}
			user.setName(name.trim());
		}
		if (birthDate != null) {
			checkAge(birthDate);
			user.setBirthDate(birthDate);
		}
		return user;
	}

	/**
	 * Rejects users under the minimum age.
	 *
	 * @param birthDate date of birth
	 * @throws InvalidUserDataException if the user is under the minimum age
	 */
	private void checkAge(LocalDate birthDate) {
		if (birthDate.plusYears(properties.minimumAge()).isAfter(today())) {
			throw new InvalidUserDataException("You must be at least " + properties.minimumAge() + " years old");
		}
	}

	/**
	 * Rejects an IP that asked for too many codes in the last hour.
	 *
	 * @param ip IP of the request
	 * @throws TooManyRequestsException if the limit was reached
	 */
	private void checkIpThrottle(String ip) {
		if (tokens.countByRequesterIpAndCreatedAtAfter(ip, clock.instant().minus(THROTTLE_WINDOW)) >= properties
			.maxTokensPerIpPerHour()) {
			throw new TooManyRequestsException("Too many requests from this address; try again later");
		}
	}

	/**
	 * Checks whether a user received too many codes in the last hour. The public requests
	 * then send nothing, silently, so the answer does not tell that the email exists.
	 *
	 * @param user user
	 * @return {@code true} if the limit was reached
	 */
	private boolean emailThrottled(AppUser user) {
		boolean throttled = tokens.countByUserAndCreatedAtAfter(user, clock.instant().minus(THROTTLE_WINDOW)) >= properties
			.maxTokensPerEmailPerHour();
		if (throttled) {
			log.warn("Code not sent: user {} received too many codes in the last hour", user.getId());
		}
		return throttled;
	}

	/**
	 * Creates a code for an action. The codes not used yet for the same action stop working.
	 *
	 * @param user owner of the code
	 * @param purpose action the code confirms
	 * @param ip IP of the request
	 * @return the code, to send by email; only its SHA-256 is stored
	 */
	private String issueToken(AppUser user, TokenPurpose purpose, String ip) {
		Instant now = clock.instant();
		tokens.findByUserAndPurposeAndUsedAtIsNull(user, purpose).forEach(old -> old.markUsed(now));
		String token = secureTokens.generate();
		tokens.save(new UserToken(user, purpose, secureTokens.hash(token), ip, now.plus(properties.tokenValidity())));
		return token;
	}

	/**
	 * Uses a code: it must exist for the action, not be used or expired, and its user must be
	 * in the expected status.
	 *
	 * @param token code sent by email
	 * @param purpose action the code confirms
	 * @param status status the user must have
	 * @return the owner of the code
	 * @throws InvalidTokenException if the code is not valid
	 */
	private AppUser useToken(String token, TokenPurpose purpose, UserStatus status) {
		Instant now = clock.instant();
		UserToken found = tokens.findByTokenHashAndPurpose(secureTokens.hash(token), purpose)
			.filter(candidate -> candidate.isUsable(now))
			.filter(candidate -> candidate.getUser().getStatus() == status)
			.orElseThrow(() -> new InvalidTokenException(
					"The code is invalid, was already used or has expired; ask for a new one"));
		found.markUsed(now);
		return found.getUser();
	}

	/**
	 * Generates a password and stores its hash.
	 *
	 * @param user owner of the password
	 * @return the password
	 */
	private String newPassword(AppUser user) {
		String password = passwordGenerator.generate();
		user.setPasswordHash(passwordEncoder.encode(password));
		return password;
	}

	/**
	 * Finds an active user.
	 *
	 * @param userId id of the user
	 * @return the user
	 * @throws InvalidCredentialsException if the user is not active
	 */
	private AppUser activeUser(long userId) {
		return users.findActiveById(userId)
			.orElseThrow(() -> new InvalidCredentialsException("The account is not active"));
	}

	/**
	 * Gives the current day in UTC.
	 *
	 * @return today
	 */
	private LocalDate today() {
		return LocalDate.now(clock);
	}

}
