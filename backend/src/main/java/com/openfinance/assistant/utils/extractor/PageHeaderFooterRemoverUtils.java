package com.openfinance.assistant.utils.extractor;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * Removes the header and footer lines that a PDF prints on each page, which are not part of
 * the document. Each document informs its own header and footer.
 */
@Component
public class PageHeaderFooterRemoverUtils {

	/**
	 * Removes the page headers and footers from a text.
	 *
	 * @param text text extracted from the PDF
	 * @param headers lines printed at the top of each page, compared after removing spaces at
	 * the ends; empty if the document has no header
	 * @param footerStart start of the footer line, which ends with the page number
	 * @return the text without page headers and footers
	 */
	public String remove(String text, Set<String> headers, String footerStart) {
		return text.lines()
			.filter(line -> !isHeaderOrFooter(line.strip(), headers, footerStart))
			.collect(Collectors.joining("\n"));
	}

	/**
	 * Checks whether a line is a page header or footer.
	 *
	 * @param line line without spaces at the ends
	 * @param headers lines printed at the top of each page
	 * @param footerStart start of the footer line
	 * @return {@code true} if the line is printed on each page
	 */
	private boolean isHeaderOrFooter(String line, Set<String> headers, String footerStart) {
		return headers.contains(line) || line.startsWith(footerStart);
	}

}
