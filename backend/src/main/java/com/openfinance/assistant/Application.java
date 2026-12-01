package com.openfinance.assistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Open Finance assistant backend.
 */
@SpringBootApplication
public class Application {

	/**
	 * Starts the Spring Boot application.
	 *
	 * @param args command-line arguments passed to Spring Boot
	 */
	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

}
