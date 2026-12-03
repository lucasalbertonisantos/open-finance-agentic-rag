package com.openfinance.assistant.entity;

/**
 * Who can still ask the model after the monthly limit of the service is reached.
 */
public enum ReleaseScope {

	/** Nobody: questions are blocked until the next month. */
	NONE,

	/** Only administrators. */
	ADMIN,

	/** Everybody, within their own limits. */
	ALL

}
