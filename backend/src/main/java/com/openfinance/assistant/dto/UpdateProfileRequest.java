package com.openfinance.assistant.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

/**
 * Change of the profile. Fields left empty keep their value; the email cannot be changed.
 *
 * @param name new name
 * @param birthDate new date of birth
 */
public record UpdateProfileRequest(@Size(max = 100) String name, @Past LocalDate birthDate) {
}
