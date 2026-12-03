package com.openfinance.assistant.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.service.UserEmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Integration tests of the client IP behind a reverse proxy, with the real Tomcat on a random
 * port: the IP recorded for a registration code must be the one the proxy sends in
 * {@code X-Forwarded-For}. The requests come from 127.0.0.1, an internal address, so Tomcat
 * trusts the header as it trusts the proxy in production; a request from a public address would
 * keep its own IP whatever header it sends.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ForwardedHeadersTests {

	private final HttpClient http = HttpClient.newHttpClient();

	@Value("${local.server.port}")
	private int port;

	@Autowired
	private JdbcTemplate jdbc;

	@MockitoBean
	private UserEmailService emails;

	/**
	 * Removes the users created, with their codes.
	 */
	@AfterEach
	void cleanUp() {
		jdbc.update("DELETE FROM app_user WHERE email LIKE '%@forwarded.example.com'");
	}

	/**
	 * Checks that, without a proxy, the IP is the one of the connection.
	 */
	@Test
	void usesTheConnectionWithoutAProxy() throws Exception {
		register("direct@forwarded.example.com", null);

		assertThat(requesterIp("direct@forwarded.example.com")).isEqualTo("127.0.0.1");
	}

	/**
	 * Checks that the IP sent by the proxy is used.
	 */
	@Test
	void usesTheClientIpSentByTheProxy() throws Exception {
		register("proxied@forwarded.example.com", "203.0.113.5");

		assertThat(requesterIp("proxied@forwarded.example.com")).isEqualTo("203.0.113.5");
	}

	/**
	 * Checks that, through several internal proxies, the client is the last address that is
	 * not internal.
	 */
	@Test
	void skipsTheInternalProxies() throws Exception {
		register("chain@forwarded.example.com", "198.51.100.7, 10.0.0.5");

		assertThat(requesterIp("chain@forwarded.example.com")).isEqualTo("198.51.100.7");
	}

	/**
	 * Registers a user through the real server.
	 *
	 * @param email email of the user
	 * @param forwardedFor value of {@code X-Forwarded-For}, or {@code null} for none
	 * @throws IOException if the request fails
	 * @throws InterruptedException if the request is interrupted
	 */
	private void register(String email, String forwardedFor) throws IOException, InterruptedException {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/users"))
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers
				.ofString("{\"email\": \"" + email + "\", \"name\": \"Ana\", \"birthDate\": \"1990-05-10\"}"));
		if (forwardedFor != null) {
			request.header("X-Forwarded-For", forwardedFor);
		}
		HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).isEqualTo(202);
	}

	/**
	 * Reads the IP recorded for the registration code of a user.
	 *
	 * @param email email of the user
	 * @return the IP
	 */
	private String requesterIp(String email) {
		return jdbc.queryForObject("""
				SELECT token.requester_ip FROM user_token token
				JOIN app_user u ON u.id = token.user_id
				WHERE u.email = ?
				""", String.class, email);
	}

}
