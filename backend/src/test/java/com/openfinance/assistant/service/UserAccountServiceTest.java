package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.UserFixtures;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests for {@link UserAccountService}.
 */
class UserAccountServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

	private static final String IP = "203.0.113.5";

	private static final LocalDate ADULT = LocalDate.of(1990, 5, 10);

	private final AppUserRepository users = mock(AppUserRepository.class);

	private final UserTokenRepository tokens = mock(UserTokenRepository.class);

	private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);

	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

	private final SecureTokenUtils secureTokens = mock(SecureTokenUtils.class);

	private final PasswordGeneratorUtils passwordGenerator = mock(PasswordGeneratorUtils.class);

	private final UserEmailService emails = mock(UserEmailService.class);

	private final UserAccountService service = service("Admin@Example.com");

	/**
	 * Makes the generated codes and passwords predictable.
	 */
	@BeforeEach
	void stubGenerators() {
		when(secureTokens.generate()).thenReturn("code");
		when(secureTokens.hash(anyString())).thenAnswer(call -> "hash-" + call.getArgument(0));
		when(passwordGenerator.generate()).thenReturn("Generated-Password-1");
		when(passwordEncoder.encode("Generated-Password-1")).thenReturn("{bcrypt}hash");
		when(users.save(any())).thenAnswer(call -> call.getArgument(0));
	}

	/**
	 * Checks that a new email creates a pending user, stores only the hash of the code, valid
	 * for 30 minutes, and sends the code.
	 */
	@Test
	void registersANewUser() {
		service.register(" Ana@Example.COM ", " Ana ", ADULT, IP);

		ArgumentCaptor<AppUser> user = ArgumentCaptor.forClass(AppUser.class);
		verify(users).save(user.capture());
		assertThat(user.getValue().getEmail()).isEqualTo("ana@example.com");
		assertThat(user.getValue().getName()).isEqualTo("Ana");
		assertThat(user.getValue().getStatus()).isEqualTo(UserStatus.PENDING);
		assertThat(user.getValue().getRole()).isEqualTo(UserRole.USER);
		UserToken token = savedToken();
		assertThat(token.getPurpose()).isEqualTo(TokenPurpose.ACTIVATION);
		assertThat(token.getTokenHash()).isEqualTo("hash-code");
		assertThat(token.getRequesterIp()).isEqualTo(IP);
		assertThat(token.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
		verify(emails).sendActivation(user.getValue(), "code", LocalDate.of(2026, 12, 2));
	}

	/**
	 * Checks the minimum age: 18 years complete on the day.
	 */
	@Test
	void requiresTheMinimumAge() {
		assertThatThrownBy(() -> service.register("ana@example.com", "Ana", LocalDate.of(2008, 12, 3), IP))
			.isInstanceOf(InvalidUserDataException.class)
			.hasMessage("You must be at least 18 years old");
		verify(users, never()).save(any());

		service.register("ana@example.com", "Ana", LocalDate.of(2008, 12, 2), IP);
		verify(users).save(any());
	}

	/**
	 * Checks that an IP that asked for too many codes is rejected.
	 */
	@Test
	void limitsTheCodesPerIp() {
		when(tokens.countByRequesterIpAndCreatedAtAfter(IP, NOW.minus(Duration.ofHours(1)))).thenReturn(10L);

		assertThatThrownBy(() -> service.register("ana@example.com", "Ana", ADULT, IP))
			.isInstanceOf(TooManyRequestsException.class);
		assertThatThrownBy(() -> service.requestPasswordReset("ana@example.com", IP))
			.isInstanceOf(TooManyRequestsException.class);
		verifyNoInteractions(emails);
	}

	/**
	 * Checks that registering an active user again changes and sends nothing.
	 */
	@Test
	void ignoresAnActiveUser() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(active));

		service.register("ana@example.com", "Other", ADULT, IP);

		assertThat(active.getName()).isEqualTo("Ana");
		verify(tokens, never()).save(any());
		verifyNoInteractions(emails);
	}

	/**
	 * Checks that a pending user receives a new code and the previous one stops working.
	 */
	@Test
	void sendsANewCodeToAPendingUser() {
		AppUser pending = UserFixtures.user(UserStatus.PENDING);
		UserToken previous = new UserToken(pending, TokenPurpose.ACTIVATION, "hash-old", IP, NOW.plusSeconds(60));
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(pending));
		when(tokens.findByUserAndPurposeAndUsedAtIsNull(pending, TokenPurpose.ACTIVATION))
			.thenReturn(List.of(previous));

		service.register("ana@example.com", "Ana Maria", ADULT, IP);

		assertThat(previous.getUsedAt()).isEqualTo(NOW);
		assertThat(pending.getName()).isEqualTo("Ana Maria");
		verify(emails).sendActivation(pending, "code", LocalDate.of(2026, 1, 15));
	}

	/**
	 * Checks that a deleted user becomes pending with the new data and keeps the deletion
	 * date until the activation, so it is still removed if not confirmed.
	 */
	@Test
	void registersADeletedUserAgainWithTheNewData() {
		AppUser deleted = UserFixtures.user(UserStatus.DELETED);
		deleted.setDeletedAt(NOW.minus(Duration.ofDays(3)));
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(deleted));

		service.register("ana@example.com", "Ana Souza", LocalDate.of(1991, 1, 1), IP);

		assertThat(deleted.getStatus()).isEqualTo(UserStatus.PENDING);
		assertThat(deleted.getName()).isEqualTo("Ana Souza");
		assertThat(deleted.getBirthDate()).isEqualTo(LocalDate.of(1991, 1, 1));
		assertThat(deleted.getDeletedAt()).isNotNull();
		verify(emails).sendActivation(deleted, "code", LocalDate.of(2026, 1, 15));
	}

	/**
	 * Checks that a user that received too many codes gets nothing, without an error that
	 * would tell the email exists.
	 */
	@Test
	void sendsNothingWhenTheEmailReceivedTooManyCodes() {
		AppUser pending = UserFixtures.user(UserStatus.PENDING);
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(pending));
		when(tokens.countByUserAndCreatedAtAfter(pending, NOW.minus(Duration.ofHours(1)))).thenReturn(3L);

		service.register("ana@example.com", "Other", ADULT, IP);

		assertThat(pending.getName()).isEqualTo("Ana");
		verify(tokens, never()).save(any());
		verifyNoInteractions(emails);
	}

	/**
	 * Checks that the activation uses the code, activates the user, clears the deletion and
	 * stores only the hash of the generated password.
	 */
	@Test
	void activatesTheUser() {
		AppUser pending = UserFixtures.user(UserStatus.PENDING);
		pending.setDeletedAt(NOW.minus(Duration.ofDays(3)));
		UserToken token = token(pending, TokenPurpose.ACTIVATION);

		String password = service.activate("code");

		assertThat(password).isEqualTo("Generated-Password-1");
		assertThat(pending.getStatus()).isEqualTo(UserStatus.ACTIVE);
		assertThat(pending.getPasswordHash()).isEqualTo("{bcrypt}hash");
		assertThat(pending.getDeletedAt()).isNull();
		assertThat(pending.getRole()).isEqualTo(UserRole.USER);
		assertThat(token.getUsedAt()).isEqualTo(NOW);
	}

	/**
	 * Checks that the configured email becomes administrator, and nobody does when none is
	 * configured.
	 */
	@Test
	void makesTheConfiguredEmailAdministrator() {
		AppUser admin = UserFixtures.user("admin@example.com", UserStatus.PENDING, UserRole.USER);
		token(admin, TokenPurpose.ACTIVATION);
		service.activate("code");
		assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);

		AppUser other = UserFixtures.user("admin@example.com", UserStatus.PENDING, UserRole.USER);
		token(other, TokenPurpose.ACTIVATION);
		service("").activate("code");
		assertThat(other.getRole()).isEqualTo(UserRole.USER);
	}

	/**
	 * Checks that unknown, expired and used codes, and codes of a user in another status, are
	 * rejected.
	 */
	@Test
	void rejectsInvalidCodes() {
		assertThatThrownBy(() -> service.activate("code")).isInstanceOf(InvalidTokenException.class);

		AppUser pending = UserFixtures.user(UserStatus.PENDING);
		UserToken expired = new UserToken(pending, TokenPurpose.ACTIVATION, "hash-code", IP, NOW);
		when(tokens.findByTokenHashAndPurpose("hash-code", TokenPurpose.ACTIVATION)).thenReturn(Optional.of(expired));
		assertThatThrownBy(() -> service.activate("code")).isInstanceOf(InvalidTokenException.class);

		UserToken used = token(pending, TokenPurpose.ACTIVATION);
		used.markUsed(NOW.minusSeconds(1));
		assertThatThrownBy(() -> service.activate("code")).isInstanceOf(InvalidTokenException.class);

		token(UserFixtures.user(UserStatus.ACTIVE), TokenPurpose.ACTIVATION);
		assertThatThrownBy(() -> service.activate("code")).isInstanceOf(InvalidTokenException.class)
			.hasMessageContaining("ask for a new one");
	}

	/**
	 * Checks that only an active user receives the code of a new password.
	 */
	@Test
	void sendsThePasswordResetCodeOnlyToActiveUsers() {
		service.requestPasswordReset("nobody@example.com", IP);

		AppUser pending = UserFixtures.user("pending@example.com", UserStatus.PENDING, UserRole.USER);
		when(users.findByEmail("pending@example.com")).thenReturn(Optional.of(pending));
		service.requestPasswordReset("pending@example.com", IP);
		verifyNoInteractions(emails);

		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(active));
		service.requestPasswordReset("ANA@example.com", IP);
		verify(emails).sendPasswordReset(active, "code");
		assertThat(savedToken().getPurpose()).isEqualTo(TokenPurpose.PASSWORD_RESET);
		assertThat(active.getPasswordHash()).isNull();
	}

	/**
	 * Checks that an active user that received too many codes gets no new password code.
	 */
	@Test
	void sendsNoPasswordResetCodeWhenTheEmailReceivedTooManyCodes() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(active));
		when(tokens.countByUserAndCreatedAtAfter(active, NOW.minus(Duration.ofHours(1)))).thenReturn(3L);

		service.requestPasswordReset("ana@example.com", IP);

		verifyNoInteractions(emails);
	}

	/**
	 * Checks that confirming a new password replaces the hash and ends every session.
	 */
	@Test
	void confirmsTheNewPassword() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		active.setPasswordHash("{bcrypt}old");
		token(active, TokenPurpose.PASSWORD_RESET);

		assertThat(service.confirmPasswordReset("code")).isEqualTo("Generated-Password-1");

		assertThat(active.getPasswordHash()).isEqualTo("{bcrypt}hash");
		verify(refreshTokens).revokeAll(active, NOW);
	}

	/**
	 * Checks that asking for the deletion sends a code, within the limit of codes.
	 */
	@Test
	void sendsTheDeletionCode() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		when(users.findActiveById(7L)).thenReturn(Optional.of(active));

		service.requestDeletion(7, IP);
		verify(emails).sendDeletionConfirmation(active, "code");
		assertThat(savedToken().getPurpose()).isEqualTo(TokenPurpose.DELETION);

		when(tokens.countByUserAndCreatedAtAfter(active, NOW.minus(Duration.ofHours(1)))).thenReturn(3L);
		assertThatThrownBy(() -> service.requestDeletion(7, IP)).isInstanceOf(TooManyRequestsException.class);
		assertThatThrownBy(() -> service.requestDeletion(8, IP)).isInstanceOf(InvalidCredentialsException.class);
	}

	/**
	 * Checks that the deletion is logical: the user is marked, loses the password and every
	 * session, and is told when it will be removed for good.
	 */
	@Test
	void deletesTheUserLogically() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		active.setPasswordHash("{bcrypt}old");
		token(active, TokenPurpose.DELETION);

		service.confirmDeletion("code");

		assertThat(active.getStatus()).isEqualTo(UserStatus.DELETED);
		assertThat(active.getDeletedAt()).isEqualTo(NOW);
		assertThat(active.getPasswordHash()).isNull();
		verify(refreshTokens).revokeAll(active, NOW);
		verify(emails).sendDeletionDone(active, LocalDate.of(2027, 1, 1));
	}

	/**
	 * Checks that the profile is only shown to active users.
	 */
	@Test
	void showsTheProfileOfActiveUsers() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		when(users.findActiveById(7L)).thenReturn(Optional.of(active));

		assertThat(service.profile(7)).isSameAs(active);
		assertThatThrownBy(() -> service.profile(8)).isInstanceOf(InvalidCredentialsException.class)
			.hasMessage("The account is not active");
	}

	/**
	 * Checks the change of the profile: empty fields are kept, the name cannot be blank and
	 * the age rule still applies.
	 */
	@Test
	void updatesTheProfile() {
		AppUser active = UserFixtures.user(UserStatus.ACTIVE);
		when(users.findActiveById(7L)).thenReturn(Optional.of(active));

		service.updateProfile(7, " Ana Maria ", null);
		assertThat(active.getName()).isEqualTo("Ana Maria");
		assertThat(active.getBirthDate()).isEqualTo(ADULT);

		service.updateProfile(7, null, LocalDate.of(1985, 3, 3));
		assertThat(active.getName()).isEqualTo("Ana Maria");
		assertThat(active.getBirthDate()).isEqualTo(LocalDate.of(1985, 3, 3));

		assertThatThrownBy(() -> service.updateProfile(7, " ", null)).isInstanceOf(InvalidUserDataException.class);
		assertThatThrownBy(() -> service.updateProfile(7, null, LocalDate.of(2010, 1, 1)))
			.isInstanceOf(InvalidUserDataException.class);
		assertThat(active.getBirthDate()).isEqualTo(LocalDate.of(1985, 3, 3));
	}

	/**
	 * Creates the service with an administrator email.
	 *
	 * @param adminEmail email that becomes administrator
	 * @return the service
	 */
	private UserAccountService service(String adminEmail) {
		return new UserAccountService(users, tokens, refreshTokens, passwordEncoder, secureTokens, passwordGenerator,
				emails, new UserProperties(Duration.ofMinutes(30), 18, 3, 10, Duration.ofDays(30), adminEmail),
				Clock.fixed(NOW, ZoneOffset.UTC));
	}

	/**
	 * Makes the code "code" valid for a user and an action.
	 *
	 * @param user owner of the code
	 * @param purpose action of the code
	 * @return the stored code
	 */
	private UserToken token(AppUser user, TokenPurpose purpose) {
		UserToken token = new UserToken(user, purpose, "hash-code", IP, NOW.plusSeconds(60));
		when(tokens.findByTokenHashAndPurpose(eq("hash-code"), eq(purpose))).thenReturn(Optional.of(token));
		return token;
	}

	/**
	 * Gets the code saved by the service.
	 *
	 * @return the saved code
	 */
	private UserToken savedToken() {
		ArgumentCaptor<UserToken> token = ArgumentCaptor.forClass(UserToken.class);
		verify(tokens).save(token.capture());
		return token.getValue();
	}

}
