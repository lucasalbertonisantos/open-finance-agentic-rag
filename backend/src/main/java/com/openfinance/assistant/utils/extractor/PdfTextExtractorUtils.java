package com.openfinance.assistant.utils.extractor;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

/**
 * Extracts the text of PDF documents, keeping the line breaks of the pages.
 */
@Component
public class PdfTextExtractorUtils {

	/**
	 * Extracts the text of all pages, in page order.
	 *
	 * @param pdf content of the PDF file
	 * @return the text of the document
	 * @throws UncheckedIOException if the content is not a readable PDF
	 */
	public String extract(byte[] pdf) {
		try (PDDocument document = Loader.loadPDF(pdf)) {
			return new PDFTextStripper().getText(document);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not read the PDF", ex);
		}
	}

}
