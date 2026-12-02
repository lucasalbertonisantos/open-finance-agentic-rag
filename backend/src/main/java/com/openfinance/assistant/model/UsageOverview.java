package com.openfinance.assistant.model;

/**
 * Usage of a user in the current period.
 *
 * @param period current period
 * @param queries questions to the model in the period
 * @param queryLimit limit of questions per period
 * @param otherCalls calls to the other APIs in the period
 * @param otherLimit limit of calls to the other APIs per period
 */
public record UsageOverview(UsagePeriod period, long queries, int queryLimit, long otherCalls, int otherLimit) {
}
