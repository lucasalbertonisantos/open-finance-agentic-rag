package com.openfinance.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Monthly limits of API calls, under {@code openfinance.usage}.
 *
 * @param queryLimit questions to the model per user
 * @param sharedIpQueryLimit questions to the model per IP, when users share it
 * @param otherLimit calls to the other APIs per user
 * @param serviceQueryLimit questions to the model of all users together, administrators included
 */
@ConfigurationProperties("openfinance.usage")
public record UsageProperties(int queryLimit, int sharedIpQueryLimit, int otherLimit, int serviceQueryLimit) {
}
