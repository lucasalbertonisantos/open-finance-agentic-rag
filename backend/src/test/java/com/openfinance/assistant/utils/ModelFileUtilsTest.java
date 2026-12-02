package com.openfinance.assistant.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for {@link ModelFileUtils}, with a local HTTP server and a temporary cache
 * folder.
 */
class ModelFileUtilsTest {

	private static final byte[] CONTENT = "file content".getBytes(StandardCharsets.UTF_8);

	// SHA-256 of CONTENT
	private static final String CONTENT_SHA256 = "e0ac3601005dfa1864f5392aabaf7d898b1b5bab854f1acb4491bcd806b76b0c";

	private static final Duration TIMEOUT = Duration.ofSeconds(5);

	private final ModelFileUtils modelFiles = new ModelFileUtils();

	private final AtomicInteger requests = new AtomicInteger();

	private HttpServer server;

	@TempDir
	private Path cache;

	/**
	 * Starts a local server that serves the file and counts the requests.
	 *
	 * @throws IOException if the server cannot start
	 */
	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/model.onnx", exchange -> {
			requests.incrementAndGet();
			exchange.sendResponseHeaders(200, CONTENT.length);
			try (OutputStream output = exchange.getResponseBody()) {
				output.write(CONTENT);
			}
		});
		server.createContext("/missing.onnx", exchange -> exchange.sendResponseHeaders(404, -1));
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
	 * Checks that the file is downloaded into a folder named after its hash.
	 */
	@Test
	void downloadsTheFileIntoTheCache() throws IOException {
		Path file = modelFiles.cachedFile(url("/model.onnx"), CONTENT_SHA256, cache, TIMEOUT);

		assertThat(file).isEqualTo(cache.resolve(CONTENT_SHA256).resolve("model.onnx"));
		assertThat(Files.readAllBytes(file)).isEqualTo(CONTENT);
	}

	/**
	 * Checks that a cached file is reused without a new download.
	 */
	@Test
	void reusesTheCachedFile() {
		modelFiles.cachedFile(url("/model.onnx"), CONTENT_SHA256, cache, TIMEOUT);

		modelFiles.cachedFile(url("/model.onnx"), CONTENT_SHA256, cache, TIMEOUT);

		assertThat(requests).hasValue(1);
	}

	/**
	 * Checks that a cached file that changed is downloaded again.
	 */
	@Test
	void downloadsAChangedFileAgain() throws IOException {
		Path file = modelFiles.cachedFile(url("/model.onnx"), CONTENT_SHA256, cache, TIMEOUT);
		Files.writeString(file, "corrupted");

		modelFiles.cachedFile(url("/model.onnx"), CONTENT_SHA256, cache, TIMEOUT);

		assertThat(requests).hasValue(2);
		assertThat(Files.readAllBytes(file)).isEqualTo(CONTENT);
	}

	/**
	 * Checks that a file with another hash is rejected and not kept.
	 */
	@Test
	void rejectsAFileWithAnotherHash() throws IOException {
		String otherHash = "0".repeat(64);

		assertThatThrownBy(() -> modelFiles.cachedFile(url("/model.onnx"), otherHash, cache, TIMEOUT))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("Unexpected file");
		try (var files = Files.walk(cache)) {
			assertThat(files.filter(Files::isRegularFile)).isEmpty();
		}
	}

	/**
	 * Checks that a failed download is rejected and not kept.
	 */
	@Test
	void rejectsAFailedDownload() throws IOException {
		assertThatThrownBy(() -> modelFiles.cachedFile(url("/missing.onnx"), CONTENT_SHA256, cache, TIMEOUT))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("404");
		try (var files = Files.walk(cache)) {
			assertThat(files.filter(Files::isRegularFile)).isEmpty();
		}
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
