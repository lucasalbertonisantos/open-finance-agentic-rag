package com.openfinance.assistant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * An email, to ask for a new password.
 *
 * @param email email of the user
 */
public record EmailRequest(@NotBlank @Email @Size(max = 254) String email) {
}
