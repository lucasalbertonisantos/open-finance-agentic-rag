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
	 * Calculates the cosine distance between an embedding and the closest chunk of the active
	 * documents.
	 *
	 * @param embedding normalized embedding, usually of a question
	 * @return the distance, from 0 (same direction) to 2, or {@code null} if no document is
	 *         active
	 */
	default Double findSmallestDistance(float[] embedding) {
		return findSmallestDistanceToVector(toVectorText(embedding));
	}

	/**
	 * Calculates the cosine distance between an embedding written as pgvector text and the
	 * closest chunk of the active documents.
	 *
	 * @param embedding embedding written as {@code [0.1,0.2,...]}
	 * @return the distance, or {@code null} if no document is active
	 */
	@Query(value = """
			SELECT chunk.embedding <=> CAST(:embedding AS vector)
			FROM document_chunk chunk
			JOIN document ON document.id = chunk.document_id
			WHERE document.status = 'ACTIVE'
			ORDER BY chunk.embedding <=> CAST(:embedding AS vector)
			LIMIT 1
			""", nativeQuery = true)
	Double findSmallestDistanceToVector(@Param("embedding") String embedding);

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
