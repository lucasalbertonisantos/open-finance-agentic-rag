package com.openfinance.assistant.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * Registration of a user.
 *
 * @param email email; it identifies the user and cannot be changed
 * @param name name
 * @param birthDate date of birth
 */
public record SignupRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 100) String name,
		@NotNull @Past LocalDate birthDate) {
}
