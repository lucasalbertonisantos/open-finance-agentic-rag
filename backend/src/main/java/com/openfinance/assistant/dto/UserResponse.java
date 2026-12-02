package com.openfinance.assistant.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UserRole;

/**
 * Profile of a user.
 *
 * @param email email
 * @param name name
 * @param birthDate date of birth
 * @param role role
 * @param registeredAt first registration
 */
public record UserResponse(String email, String name, LocalDate birthDate, UserRole role, Instant registeredAt) {

	/**
	 * Creates the response from a user.
	 *
	 * @param user user
	 * @return the response
	 */
	public static UserResponse of(AppUser user) {
		return new UserResponse(user.getEmail(), user.getName(), user.getBirthDate(), user.getRole(),
				user.getCreatedAt());
	}

}
