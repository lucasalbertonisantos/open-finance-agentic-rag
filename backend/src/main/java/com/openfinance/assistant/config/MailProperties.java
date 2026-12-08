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
 * @param siteUrl address of the site, such as {@code https://example.com}, whose pages the emails
 *        point to for pasting the codes
 */
@ConfigurationProperties("openfinance.mail")
public record MailProperties(String provider, String from, String fromName, String siteUrl) {
}
