package com.openfinance.assistant.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Rules of the user accounts, under {@code openfinance.users}.
 *
 * @param tokenValidity validity of the tokens sent by email
 * @param minimumAge minimum age to register
 * @param maxTokensPerEmailPerHour tokens a user can receive per hour
 * @param maxTokensPerIpPerHour tokens an IP can ask for per hour
 * @param retentionAfterDeletion time a deleted account is kept before it is removed for good
 * @param adminEmail email that becomes administrator when activated; empty for none
 */
@ConfigurationProperties("openfinance.users")
public record UserProperties(Duration tokenValidity, int minimumAge, int maxTokensPerEmailPerHour,
		int maxTokensPerIpPerHour, Duration retentionAfterDeletion, String adminEmail) {
}
