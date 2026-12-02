package com.openfinance.assistant.entity;

/**
 * Role of a user, which decides the APIs it can call.
 */
public enum UserRole {

	/** Uses the assistant, within the monthly limits. */
	USER,

	/** Also manages the documents; has no monthly limits. */
	ADMIN

}
