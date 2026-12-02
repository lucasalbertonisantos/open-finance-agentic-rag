package com.openfinance.assistant.entity;

/**
 * Stage of the life cycle of a user.
 */
public enum UserStatus {

	/** Registered, waiting for the confirmation sent by email. */
	PENDING,

	/** Confirmed; can log in. */
	ACTIVE,

	/** Deleted by the user; removed for good after the retention period. */
	DELETED

}
