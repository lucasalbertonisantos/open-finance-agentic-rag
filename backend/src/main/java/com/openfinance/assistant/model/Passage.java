package com.openfinance.assistant.model;

/**
 * A passage of a document sent to the model as a source.
 *
 * @param documentCode code of the document, such as {@code RES_CONJ_1}
 * @param documentName name of the document
 * @param version version of the document
 * @param section section of the passage
 * @param text text of the passage
 */
public record Passage(String documentCode, String documentName, String version, String section, String text) {

	/**
	 * Gives the title shown to the model and returned in the citations.
	 *
	 * @return the name of the document and the section
	 */
	public String title() {
		return section == null || section.isBlank() ? documentName : documentName + " - " + section;
	}

}
