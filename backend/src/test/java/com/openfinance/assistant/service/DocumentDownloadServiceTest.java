package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import com.openfinance.assistant.exception.DocumentDownloadException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

/**
 * Unit tests for {@link DocumentDownloadService}, with a local HTTP server instead of the
 * real sources.
 */
class DocumentDownloadServiceTest {

	private static final byte[] CONTENT = "file content".getBytes(StandardCharsets.UTF_8);

	private static final DataSize MAX_SIZE = DataSize.ofKilobytes(1);

	private final DocumentDownloadService downloader = new DocumentDownloadService(Duration.ofSeconds(5), MAX_SIZE,
			"test-agent");

	private HttpServer server;

	/**
	 * Starts a local server with one path per scenario.
	 *
	 * @throws IOException if the server cannot start
	 */
	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		respond("/ok", 200, CONTENT);
		respond("/not-found", 404, new byte[0]);
		respond("/gone", 410, new byte[0]);
		respond("/error", 500, new byte[0]);
		respond("/not-modified", 304, new byte[0]);
		respond("/too-large", 200, new byte[(int) MAX_SIZE.toBytes() + 1]);
		server.start();
	}

	/**
	 * Stops the local server.
	 */
	@AfterEach
	void stopServer() {
		server.stop(0);
	}

	/**
	 * Checks that the content of a successful response is returned.
	 */
	@Test
	void downloadsTheContent() {
		assertThat(downloader.download(url("/ok"))).isEqualTo(CONTENT);
	}

	/**
	 * Checks that 404 is reported as a missing source.
	 */
	@Test
	void reportsNotFound() {
		assertThatThrownBy(() -> downloader.download(url("/not-found"))).isInstanceOf(DocumentDownloadException.class)
			.extracting(ex -> ((DocumentDownloadException) ex).isNotFound())
			.isEqualTo(true);
	}

	/**
	 * Checks that 410 is reported as a missing source.
	 */
	@Test
	void reportsGoneAsNotFound() {
		assertThatThrownBy(() -> downloader.download(url("/gone"))).isInstanceOf(DocumentDownloadException.class)
			.extracting(ex -> ((DocumentDownloadException) ex).isNotFound())
			.isEqualTo(true);
	}

	/**
	 * Checks that a server error is reported as temporary.
	 */
	@Test
	void reportsAServerErrorAsTemporary() {
		assertThatThrownBy(() -> downloader.download(url("/error"))).isInstanceOf(DocumentDownloadException.class)
			.extracting(ex -> ((DocumentDownloadException) ex).isNotFound())
			.isEqualTo(false);
	}

	/**
	 * Checks that a response that is not 2xx, such as 304, is not taken as content.
	 */
	@Test
	void rejectsAResponseThatIsNotSuccessful() {
		assertThatThrownBy(() -> downloader.download(url("/not-modified"))).isInstanceOf(DocumentDownloadException.class)
			.hasMessageContaining("304");
	}

	/**
	 * Checks that a source that cannot be reached is reported as temporary.
	 */
	@Test
	void reportsAnUnreachableSourceAsTemporary() {
		String url = url("/ok");
		server.stop(0);

		assertThatThrownBy(() -> downloader.download(url)).isInstanceOf(DocumentDownloadException.class)
			.extracting(ex -> ((DocumentDownloadException) ex).isNotFound())
			.isEqualTo(false);
	}

	/**
	 * Checks that content larger than the limit is rejected.
	 */
	@Test
	void rejectsContentLargerThanTheLimit() {
		assertThatThrownBy(() -> downloader.download(url("/too-large"))).isInstanceOf(DocumentDownloadException.class)
			.hasMessageContaining("larger than");
	}

	/**
	 * Answers a path with a fixed status and content.
	 *
	 * @param path path of the request
	 * @param status HTTP status
	 * @param body content of the response
	 */
	private void respond(String path, int status, byte[] body) {
		server.createContext(path, exchange -> {
			exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
			try (OutputStream output = exchange.getResponseBody()) {
				output.write(body);
			}
		});
	}

	/**
	 * Builds the URL of a path on the local server.
	 *
	 * @param path path of the request
	 * @return the full URL
	 */
	private String url(String path) {
		return "http://127.0.0.1:" + server.getAddress().getPort() + path;
	}

}
