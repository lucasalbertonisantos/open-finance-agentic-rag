package com.openfinance.assistant.entity;

/**
 * Stages of the life cycle of a document.
 */
public enum DocumentStatus {

	/** Registered, but not implemented yet. */
	PLANNED,

	/** Implemented and validated. The only status used in answers. */
	ACTIVE,

	/** Its source changed and the change has to be reviewed. */
	REVIEW,

	/** Revoked, or without a valid source. */
	DEACTIVATED

}
