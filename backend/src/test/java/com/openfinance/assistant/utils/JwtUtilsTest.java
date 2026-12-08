package com.openfinance.assistant.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.function.Consumer;

import com.openfinance.assistant.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Unit tests for {@link JwtUtils}.
 */
class JwtUtilsTest {

	private final JwtUtils utils = new JwtUtils();

	/**
	 * Checks that the id of the user is the subject of the token.
	 */
	@Test
	void readsTheUserIdFromTheSubject() {
		assertThat(utils.userId(token(jwt -> jwt.subject("42")))).isEqualTo(42L);
	}

	/**
	 * Checks that a subject that is not a number is refused.
	 */
	@Test
	void refusesASubjectThatIsNotANumber() {
		assertThatThrownBy(() -> utils.userId(token(jwt -> jwt.subject("ana"))))
			.isInstanceOf(NumberFormatException.class);
	}

	/**
	 * Checks that only the administrator role makes an administrator, and that a token without
	 * roles is not one.
	 */
	@Test
	void recognizesAnAdministrator() {
		assertThat(utils.isAdmin(token(jwt -> jwt.claim(SecurityConfig.ROLES_CLAIM, List.of("ADMIN"))))).isTrue();
		assertThat(utils.isAdmin(token(jwt -> jwt.claim(SecurityConfig.ROLES_CLAIM, List.of("USER", "ADMIN")))))
			.isTrue();
		assertThat(utils.isAdmin(token(jwt -> jwt.claim(SecurityConfig.ROLES_CLAIM, List.of("USER"))))).isFalse();
		assertThat(utils.isAdmin(token(jwt -> jwt.claim("other", "x")))).isFalse();
	}

	/**
	 * Builds a token with a subject and the changes asked.
	 *
	 * @param changes changes to the token
	 * @return the token
	 */
	private Jwt token(Consumer<Jwt.Builder> changes) {
		Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "HS256").subject("1");
		changes.accept(builder);
		return builder.build();
	}

}
