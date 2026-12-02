package com.openfinance.assistant.service;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

/**
 * Removes the revoked wording of amended regulations.
 *
 * <p>
 * The Banco Central do Brasil website keeps the former wording of amended provisions
 * struck through, next to the current one. The assistant must answer only with the current
 * wording, so the struck-through text is removed before the HTML becomes text.
 */
@Service
public class RevokedWordingRemoverService {

	/** Tags of struck-through text, used for revoked wording. */
	private static final String STRUCK_THROUGH = "s, strike, del";

	/**
	 * Removes the struck-through text of an HTML, keeping everything else unchanged.
	 *
	 * @param html HTML of the regulation
	 * @return the HTML without revoked wording
	 */
	public String remove(String html) {
		org.jsoup.nodes.Document document = Jsoup.parse(html);
		document.outputSettings().prettyPrint(false);
		document.select(STRUCK_THROUGH).remove();
		return document.body().html();
	}

}
