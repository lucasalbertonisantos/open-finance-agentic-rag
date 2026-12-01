package com.openfinance.assistant.repository;

import java.util.List;
import java.util.Optional;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Access to the document table. Spring Data creates the implementation.
 */
public interface DocumentRepository extends JpaRepository<Document, Long> {

	/**
	 * Finds a document by its code.
	 *
	 * @param code code of the document, such as {@code RES_CONJ_1}
	 * @return the document, or empty if the code is not registered
	 */
	Optional<Document> findByCode(String code);

	/**
	 * Finds the documents in a status.
	 *
	 * @param status status of the documents
	 * @return the documents, or an empty list if there are none
	 */
	List<Document> findByStatus(DocumentStatus status);

}
