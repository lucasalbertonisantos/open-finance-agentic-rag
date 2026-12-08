package com.openfinance.assistant.config;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * General beans of the application.
 */
@Configuration
@EnableConfigurationProperties({ UserProperties.class, UsageProperties.class, AnswerProperties.class,
		MailProperties.class, SearchProperties.class })
public class ApplicationConfig {

	/**
	 * Provides the clock, in UTC. Services read the time from it, so tests can fix it.
	 *
	 * @return the system clock in UTC
	 */
	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

}
