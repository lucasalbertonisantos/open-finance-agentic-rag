package com.openfinance.assistant.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Provides large model files that are not part of the project: each one is downloaded once,
 * checked against its SHA-256 and kept in a local cache.
 *
 * <p>
 * The file is saved under a folder named after its hash, so a different version never
 * replaces another one by mistake. A cached file whose hash no longer matches is downloaded
 * again.
 */
@Slf4j
@Component
public class ModelFileUtils {

	private static final int BUFFER_SIZE = 1024 * 1024;

	private static final String PARTIAL_SUFFIX = ".part";

	private final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();

	/**
	 * Returns the cached file, downloading it first if it is missing or changed.
	 *
	 * @param url address of the file, pinned to a fixed version
	 * @param expectedSha256 SHA-256 the file must have
	 * @param cacheDirectory folder of the local cache
	 * @param timeout longest time to download the file
	 * @return the path of the checked file
	 * @throws IllegalStateException if the download fails or the hash differs
	 */
	public Path cachedFile(String url, String expectedSha256, Path cacheDirectory, Duration timeout) {
		Path target = cacheDirectory.resolve(expectedSha256).resolve(fileName(url));
		if (Files.exists(target)) {
			if (sha256(target).equals(expectedSha256)) {
				return target;
			}
			log.warn("Cached file {} changed; downloading it again", target);
		}
		download(url, expectedSha256, target, timeout);
		return target;
	}

	/**
	 * Downloads a file to a temporary name, checks its hash and only then gives it the final
	 * name, so an interrupted or wrong download never looks like a valid file.
	 *
	 * @param url address of the file
	 * @param expectedSha256 SHA-256 the file must have
	 * @param target final path of the file
	 * @param timeout longest time to download the file
	 * @throws IllegalStateException if the download fails or the hash differs
	 */
	private void download(String url, String expectedSha256, Path target, Duration timeout) {
		Path partial = target.resolveSibling(target.getFileName() + PARTIAL_SUFFIX);
		log.info("Downloading {}", url);
		try {
			Files.createDirectories(target.getParent());
			HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).GET().build();
			HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(partial));
			if (response.statusCode() / 100 != 2) {
				throw new IllegalStateException("Download failed with status " + response.statusCode() + ": " + url);
			}
			String actualSha256 = sha256(partial);
			if (!actualSha256.equals(expectedSha256)) {
				throw new IllegalStateException("Unexpected file " + url + ": SHA-256 " + actualSha256);
			}
			Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
		catch (IOException ex) {
			throw new IllegalStateException("Could not download " + url, ex);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Download interrupted: " + url, ex);
		}
		finally {
			deleteIfExists(partial);
		}
	}

	/**
	 * Returns the name of the file in a URL, such as {@code model.onnx}.
	 *
	 * @param url address of the file
	 * @return the last part of the path
	 */
	private String fileName(String url) {
		String path = URI.create(url).getPath();
		return path.substring(path.lastIndexOf('/') + 1);
	}

	/**
	 * Calculates the SHA-256 of a file, reading it in blocks to avoid loading it in memory.
	 *
	 * @param file file to hash
	 * @return the hash in 64 hexadecimal characters
	 */
	private String sha256(Path file) {
		try (InputStream input = Files.newInputStream(file)) {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buffer = new byte[BUFFER_SIZE];
			int read = input.read(buffer);
			while (read >= 0) {
				digest.update(buffer, 0, read);
				read = input.read(buffer);
			}
			return HexFormat.of().formatHex(digest.digest());
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not read " + file, ex);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 is not available", ex);
		}
	}

	/**
	 * Deletes a file if it exists, ignoring failures.
	 *
	 * @param file file to delete
	 */
	private void deleteIfExists(Path file) {
		try {
			Files.deleteIfExists(file);
		}
		catch (IOException ex) {
			log.warn("Could not delete {}", file, ex);
		}
	}

}
