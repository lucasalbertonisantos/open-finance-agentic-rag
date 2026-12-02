package com.openfinance.assistant.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.openfinance.assistant.exception.DocumentDownloadException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;

/**
 * Downloads the content of documents from their official sources. The limits are set by the
 * {@code openfinance.download.*} properties.
 */
@Service
public class DocumentDownloadService {

	private final Duration timeout;

	/** Largest content accepted, to protect the memory of the application. */
	private final int maxBytes;

	private final String userAgent;

	private final HttpClient client;

	/**
	 * Creates the service with the configured limits.
	 *
	 * @param timeout longest wait to connect and to receive the response
	 * @param maxSize largest content accepted
	 * @param userAgent identification sent to the sources
	 */
	public DocumentDownloadService(@Value("${openfinance.download.timeout}") Duration timeout,
			@Value("${openfinance.download.max-size}") DataSize maxSize,
			@Value("${openfinance.download.user-agent}") String userAgent) {
		this.timeout = timeout;
		this.maxBytes = Math.toIntExact(maxSize.toBytes());
		this.userAgent = userAgent;
		this.client = HttpClient.newBuilder()
			.connectTimeout(timeout)
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();
	}

	/**
	 * Downloads the content of a URL.
	 *
	 * @param url address of the file
	 * @return the content of the file
	 * @throws DocumentDownloadException if the source does not answer with success, takes too
	 * long, or sends more than the maximum size
	 */
	public byte[] download(String url) {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
			.timeout(timeout)
			.header("User-Agent", userAgent)
			.GET()
			.build();
		try {
			HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream body = response.body()) {
				checkStatus(url, response.statusCode());
				return readLimited(url, body);
			}
		}
		catch (IOException ex) {
			throw new DocumentDownloadException("Could not download " + url, false, ex);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new DocumentDownloadException("Download interrupted: " + url, false, ex);
		}
	}

	/**
	 * Rejects responses that are not successful.
	 *
	 * @param url address of the file
	 * @param status HTTP status of the response
	 * @throws DocumentDownloadException if the status is not 2xx
	 */
	private void checkStatus(String url, int status) {
		if (status == 404 || status == 410) {
			throw new DocumentDownloadException("Source not found (" + status + "): " + url, true, null);
		}
		if (status < 200 || status >= 300) {
			throw new DocumentDownloadException("Source answered " + status + ": " + url, false, null);
		}
	}

	/**
	 * Reads the content, stopping if it is larger than the maximum size.
	 *
	 * @param url address of the file
	 * @param body content of the response
	 * @return the content
	 * @throws IOException if the content cannot be read
	 */
	private byte[] readLimited(String url, InputStream body) throws IOException {
		byte[] content = body.readNBytes(maxBytes + 1);
		if (content.length > maxBytes) {
			throw new DocumentDownloadException("Content larger than " + maxBytes + " bytes: " + url, false, null);
		}
		return content;
	}

}
