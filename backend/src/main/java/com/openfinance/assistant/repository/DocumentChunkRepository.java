package com.openfinance.assistant.repository;

import java.util.Collection;
import java.util.List;
import java.util.StringJoiner;

import com.openfinance.assistant.model.HybridSettings;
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
			SELECT chunk.id AS "id", chunk.position AS "position",
			       document.code AS "documentCode", document.name AS "documentName",
			       document.version AS "version", chunk.section AS "section", chunk.text AS "text",
			       chunk.embedding <=> CAST(:embedding AS vector) AS "distance",
			       CAST(ROW_NUMBER() OVER (ORDER BY chunk.embedding <=> CAST(:embedding AS vector)) AS INTEGER)
			           AS "vectorRank",
			       CAST(NULL AS INTEGER) AS "keywordRank"
			FROM document_chunk chunk
			JOIN document ON document.id = chunk.document_id
			WHERE document.status = 'ACTIVE'
			ORDER BY chunk.embedding <=> CAST(:embedding AS vector)
			LIMIT :limit
			""", nativeQuery = true)
	List<NearestPassage> findNearestPassagesToVector(@Param("embedding") String embedding,
			@Param("limit") int limit);

	/**
	 * Finds the passages of active documents by the hybrid search: the closest by embedding and
	 * the ones with the rare words of the question, the two lists combined by Reciprocal Rank
	 * Fusion.
	 *
	 * @param embedding normalized embedding of the question
	 * @param question text of the question, for the keyword search
	 * @param limit largest number of passages
	 * @param settings candidates, fusion and keyword settings
	 * @return the passages, best first
	 */
	default List<NearestPassage> findHybridPassages(float[] embedding, String question, int limit,
			HybridSettings settings) {
		return findHybridPassagesToVector(toVectorText(embedding), question, limit, settings.candidates(),
				settings.rrfK(), settings.keywordWeight(), settings.maxTermFrequency(),
				settings.keywordNormalization());
	}

	/**
	 * Runs the hybrid search with the embedding written as pgvector text.
	 * <p>
	 * The keyword search uses only the rare words of the question: the ones present in at most
	 * {@code maxTermFrequency} of the active passages, counted by {@code ts_stat}. Words such as
	 * "dados" or "compartilhamento", present in most passages, would bring long and generic
	 * passages to the top of every search. The remaining words are joined with OR: with AND, a
	 * question would need all of them in the same passage. Without rare words, the keyword list
	 * is empty and the vector list decides alone.
	 *
	 * @param embedding embedding written as {@code [0.1,0.2,...]}
	 * @param question text of the question
	 * @param limit largest number of passages
	 * @param candidates passages taken from each list
	 * @param rrfK constant of the fusion
	 * @param keywordWeight weight of the keyword list in the fusion
	 * @param maxTermFrequency largest share of the passages that may contain a searched word
	 * @param keywordNormalization length compensation of {@code ts_rank_cd}
	 * @return the passages, best first
	 */
	@Query(value = """
			WITH active AS (
			    SELECT count(*) AS chunks
			    FROM document_chunk chunk
			    JOIN document ON document.id = chunk.document_id
			    WHERE document.status = 'ACTIVE'
			),
			frequency AS (
			    SELECT word, ndoc
			    FROM ts_stat('SELECT chunk.search_vector FROM document_chunk chunk
			                  JOIN document ON document.id = chunk.document_id
			                  WHERE document.status = ''ACTIVE'' ')
			),
			terms AS (
			    SELECT CAST(string_agg(quote_literal(question_word.lexeme), ' | ') AS tsquery) AS query
			    FROM unnest(tsvector_to_array(to_tsvector('portuguese_unaccent', :question))) AS question_word(lexeme)
			    JOIN frequency ON frequency.word = question_word.lexeme
			    CROSS JOIN active
			    WHERE frequency.ndoc <= :maxTermFrequency * active.chunks
			),
			by_vector AS (
			    SELECT chunk.id,
			           ROW_NUMBER() OVER (ORDER BY chunk.embedding <=> CAST(:embedding AS vector)) AS rank
			    FROM document_chunk chunk
			    JOIN document ON document.id = chunk.document_id
			    WHERE document.status = 'ACTIVE'
			    ORDER BY chunk.embedding <=> CAST(:embedding AS vector)
			    LIMIT :candidates
			),
			by_keywords AS (
			    SELECT chunk.id,
			           ROW_NUMBER() OVER (ORDER BY ts_rank_cd(chunk.search_vector, terms.query, :keywordNormalization) DESC,
			                              chunk.id) AS rank
			    FROM document_chunk chunk
			    JOIN document ON document.id = chunk.document_id
			    CROSS JOIN terms
			    WHERE document.status = 'ACTIVE' AND chunk.search_vector @@ terms.query
			    ORDER BY rank
			    LIMIT :candidates
			),
			fused AS (
			    SELECT COALESCE(by_vector.id, by_keywords.id) AS id,
			           by_vector.rank AS vector_rank,
			           by_keywords.rank AS keyword_rank,
			           COALESCE(1.0 / (:rrfK + by_vector.rank), 0)
			               + :keywordWeight * COALESCE(1.0 / (:rrfK + by_keywords.rank), 0) AS score
			    FROM by_vector
			    FULL OUTER JOIN by_keywords ON by_keywords.id = by_vector.id
			)
			SELECT chunk.id AS "id", chunk.position AS "position",
			       document.code AS "documentCode", document.name AS "documentName",
			       document.version AS "version", chunk.section AS "section", chunk.text AS "text",
			       chunk.embedding <=> CAST(:embedding AS vector) AS "distance",
			       CAST(fused.vector_rank AS INTEGER) AS "vectorRank",
			       CAST(fused.keyword_rank AS INTEGER) AS "keywordRank"
			FROM fused
			JOIN document_chunk chunk ON chunk.id = fused.id
			JOIN document ON document.id = chunk.document_id
			ORDER BY fused.score DESC, fused.vector_rank NULLS LAST, fused.keyword_rank
			LIMIT :limit
			""", nativeQuery = true)
	List<NearestPassage> findHybridPassagesToVector(@Param("embedding") String embedding,
			@Param("question") String question, @Param("limit") int limit, @Param("candidates") int candidates,
			@Param("rrfK") int rrfK, @Param("keywordWeight") double keywordWeight,
			@Param("maxTermFrequency") double maxTermFrequency,
			@Param("keywordNormalization") int keywordNormalization);

	/**
	 * A passage found by {@link #findNearestPassages(float[], int)} or
	 * {@link #findHybridPassages(float[], String, int, HybridSettings)}.
	 */
	interface NearestPassage {

		/**
		 * Gives the id of the chunk.
		 *
		 * @return the id
		 */
		Long getId();

		/**
		 * Gives the order of the chunk in its document.
		 *
		 * @return the position, from 0
		 */
		Integer getPosition();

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

		/**
		 * Gives the place of the passage in the search by embeddings.
		 *
		 * @return the place, from 1, or {@code null} if not among the candidates
		 */
		Integer getVectorRank();

		/**
		 * Gives the place of the passage in the search by keywords.
		 *
		 * @return the place, from 1, or {@code null} if not found by keywords
		 */
		Integer getKeywordRank();

	}

	/**
	 * A part of a split section next to a passage found, read by the projection.
	 */
	interface NeighborPart extends NearestPassage {

		/**
		 * Gives the id of the passage found whose section this part belongs to.
		 *
		 * @return the id of the passage found
		 */
		Long getNeighborOf();

	}

	/**
	 * Finds the other parts of the sections split in parts, next to the passages found: a long
	 * section is split in parts, and the facts of a question may be in a part that the search did
	 * not choose. Sections in one piece have no other part.
	 *
	 * @param embedding normalized embedding of the question, for the distance of each part
	 * @param ids ids of the passages found
	 * @param partsAround parts taken before and after each passage found
	 * @return the parts, by passage found and position, without the passages found themselves
	 */
	default List<NeighborPart> findNeighborParts(float[] embedding, Collection<Long> ids, int partsAround) {
		return findNeighborPartsToVector(toVectorText(embedding), ids, partsAround);
	}

	/**
	 * Finds the other parts of split sections with the embedding written as pgvector text. The
	 * parts of a section are next to each other in the document and share the section label
	 * before {@code " (part "}.
	 *
	 * @param embedding embedding written as {@code [0.1,0.2,...]}
	 * @param ids ids of the passages found
	 * @param partsAround parts taken before and after each passage found
	 * @return the parts, by passage found and position
	 */
	@Query(value = """
			SELECT chosen.id AS "neighborOf", chunk.id AS "id", chunk.position AS "position",
			       document.code AS "documentCode", document.name AS "documentName",
			       document.version AS "version", chunk.section AS "section", chunk.text AS "text",
			       chunk.embedding <=> CAST(:embedding AS vector) AS "distance",
			       CAST(NULL AS INTEGER) AS "vectorRank",
			       CAST(NULL AS INTEGER) AS "keywordRank"
			FROM document_chunk chosen
			JOIN document_chunk chunk ON chunk.document_id = chosen.document_id
			    AND chunk.position BETWEEN chosen.position - :partsAround AND chosen.position + :partsAround
			    AND chunk.id <> chosen.id
			    AND split_part(chunk.section, ' (part ', 1) = split_part(chosen.section, ' (part ', 1)
			JOIN document ON document.id = chunk.document_id
			WHERE chosen.id IN (:ids) AND chosen.section LIKE '% (part %'
			ORDER BY chosen.id, chunk.position
			""", nativeQuery = true)
	List<NeighborPart> findNeighborPartsToVector(@Param("embedding") String embedding,
			@Param("ids") Collection<Long> ids, @Param("partsAround") int partsAround);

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
