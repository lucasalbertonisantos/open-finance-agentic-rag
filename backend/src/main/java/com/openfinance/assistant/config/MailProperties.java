package com.openfinance.assistant.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the emails sent by the application, under {@code openfinance.mail}. The server and
 * its credentials are the {@code spring.mail} settings of Spring Boot.
 *
 * @param provider {@code log} writes the emails to the log, for development; {@code smtp} sends
 *        them
 * @param from address of the sender, such as {@code noreply@example.com}; required to send
 * @param fromName name shown with the sender
 */
@ConfigurationProperties("openfinance.mail")
public record MailProperties(String provider, String from, String fromName) {
}
