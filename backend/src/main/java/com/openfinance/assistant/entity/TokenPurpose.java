package com.openfinance.assistant.entity;

/**
 * Action confirmed by a token sent by email.
 */
public enum TokenPurpose {

	/** Confirms the registration and generates the password. */
	ACTIVATION,

	/** Generates a new password. */
	PASSWORD_RESET,

	/** Confirms the deletion of the account. */
	DELETION

}
