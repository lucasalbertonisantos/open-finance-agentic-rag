package com.openfinance.assistant.entity;

/**
 * Kind of API call counted for the monthly limits.
 */
public enum UsageKind {

	/** A call to the API that asks the model. */
	QUERY,

	/** A call to any other authenticated API. */
	OTHER

}
