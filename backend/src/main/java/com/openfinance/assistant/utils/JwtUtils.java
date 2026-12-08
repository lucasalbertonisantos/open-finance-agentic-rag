package com.openfinance.assistant.utils;

import java.util.List;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.entity.UserRole;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Reads the user from an access token: the id is the subject, the roles are in the roles claim.
 */
@Component
public class JwtUtils {

	/**
	 * Gives the id of the user of a token.
	 *
	 * @param jwt access token
	 * @return the id of the user
	 */
	public long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}

	/**
	 * Checks whether a token belongs to an administrator.
	 *
	 * @param jwt access token
	 * @return {@code true} if it has the administrator role
	 */
	public boolean isAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList(SecurityConfig.ROLES_CLAIM);
		return roles != null && roles.contains(UserRole.ADMIN.name());
	}

}
