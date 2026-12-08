package com.openfinance.assistant.repository;

import java.util.List;
import java.util.StringJoiner;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Access to the chunks of the documents and to the search by embedding.
 */
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

	/**
	 * Finds the chunks of a document, in document order.
	 *
	 * @param document document of the chunks
	 * @return the chunks, or an empty list if there are none
	 */
	List<DocumentChunk> findByDocumentOrderByPosition(Document document);

	/**
	 * Counts the chunks of a document.
	 *
	 * @param document document of the chunks
	 * @return the number of chunks
	 */
	long countByDocument(Document document);

	/**
	 * Deletes all chunks of a document, before its new chunks are saved.
	 *
	 * @param document document of the chunks
	 * @return the number of deleted chunks
	 */
	@Transactional
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from DocumentChunk chunk where chunk.document = :document")
	int deleteByDocument(@Param("document") Document document);

	/**
	 * Finds the chunks of active documents closest to an embedding, by cosine distance.
	 *
	 * @param embedding normalized embedding, usually of a question
	 * @param limit largest number of chunks
	 * @return the chunks, closest first
	 */
	default List<DocumentChunk> findNearest(float[] embedding, int limit) {
		return findNearestToVector(toVectorText(embedding), limit);
	}

	/**
	 * Finds the chunks of active documents closest to an embedding written as pgvector text.
	 * The {@code <=>} operator of pgvector calculates the cosine distance.
	 *
	 * @param embedding embedding written as {@code [0.1,0.2,...]}
	 * @param limit largest number of chunks
	 * @return the chunks, closest first
	 */
	@Query(value = """
			SELECT chunk.*
			FROM document_chunk chunk
			JOIN document ON document.id = chunk.document_id
			WHERE document.status = 'ACTIVE'
			ORDER BY chunk.embedding <=> CAST(:embedding AS vector)
			LIMIT :limit
			""", nativeQuery = true)
	List<DocumentChunk> findNearestToVector(@Param("embedding") String embedding, @Param("limit") int limit);

	/**
	 * Finds the passages of active documents closest to an embedding, with their distance, in
	 * one query.
	 *
	 * @param embedding normalized embedding, usually of a question
	 * @param limit largest number of passages
	 * @return the passages, closest first
	 */
	default List<NearestPassage> findNearestPassages(float[] embedding, int limit) {
		return findNearestPassagesToVector(toVectorText(embedding), limit);
	}

	/**
	 * Finds the passages of active documents closest to an embedding written as pgvector text.
	 *
	 * @param embedding embedding written as {@code [0.1,0.2,...]}
	 * @param limit largest number of passages
	 * @return the passages, closest first
	 */
	@Query(value = """
			SELECT document.code AS "documentCode", document.name AS "documentName",
			       document.version AS "version", chunk.section AS "section", chunk.text AS "text",
			       chunk.embedding <=> CAST(:embedding AS vector) AS "distance"
			FROM document_chunk chunk
			JOIN document ON document.id = chunk.document_id
			WHERE document.status = 'ACTIVE'
			ORDER BY chunk.embedding <=> CAST(:embedding AS vector)
			LIMIT :limit
			""", nativeQuery = true)
	List<NearestPassage> findNearestPassagesToVector(@Param("embedding") String embedding,
			@Param("limit") int limit);

	/**
	 * A passage found by {@link #findNearestPassages(float[], int)}.
	 */
	interface NearestPassage {

		/**
		 * Gives the code of the document.
		 *
		 * @return the code of the document
		 */
		String getDocumentCode();

		/**
		 * Gives the name of the document.
		 *
		 * @return the name of the document
		 */
		String getDocumentName();

		/**
		 * Gives the version of the document.
		 *
		 * @return the version of the document
		 */
		String getVersion();

		/**
		 * Gives the section of the passage.
		 *
		 * @return the section, or {@code null}
		 */
		String getSection();

		/**
		 * Gives the text of the passage.
		 *
		 * @return the text
		 */
		String getText();

		/**
		 * Gives the cosine distance to the embedding searched.
		 *
		 * @return the distance, from 0 (same direction) to 2
		 */
		Double getDistance();

	}

	/**
	 * Writes an embedding in the text format of pgvector, such as {@code [0.1,0.2]}.
	 *
	 * @param embedding embedding to write
	 * @return the embedding as text
	 */
	static String toVectorText(float[] embedding) {
		StringJoiner values = new StringJoiner(",", "[", "]");
		for (float value : embedding) {
			values.add(Float.toString(value));
		}
		return values.toString();
	}

}
