package com.openfinance.assistant.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;

import java.util.List;

import com.openfinance.assistant.TestcontainersConfiguration;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentChunk;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.model.HybridSettings;
import com.openfinance.assistant.repository.DocumentChunkRepository.NeighborPart;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests of {@link DocumentChunkRepository} with PostgreSQL and pgvector. They
 * require Docker. Each test is rolled back. The embeddings are simple vectors made by hand,
 * because these tests check the database, not the model.
 */
@Tag("integration")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DocumentChunkRepositoryTests {

	@Autowired
	private DocumentChunkRepository chunks;

	@Autowired
	private DocumentRepository documents;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;

	private Document active;

	private Document planned;

	/**
	 * Checks that the other parts of a split section next to a passage are found, and not the
	 * parts of another section nor anything for a section in one piece; and that the searches
	 * give the id and position of each passage.
	 */
	@Test
	void findsTheOtherPartsOfASplitSection() {
		DocumentChunk first = chunks.save(chunk(active, 0, "Art. 1º (part 1 of 3)", "Primeira parte.", unit(0)));
		DocumentChunk second = chunks.save(chunk(active, 1, "Art. 1º (part 2 of 3)", "Segunda parte.", unit(1)));
		DocumentChunk third = chunks.save(chunk(active, 2, "Art. 1º (part 3 of 3)", "Terceira parte.", unit(2)));
		chunks.save(chunk(active, 3, "Art. 2º (part 1 of 2)", "Outro artigo.", unit(3)));
		DocumentChunk whole = chunks.save(chunk(active, 5, "Art. 3º", "Artigo inteiro.", unit(0)));
		chunks.flush();

		assertThat(chunks.findNeighborParts(unit(0), List.of(second.getId()), 1))
			.extracting(NeighborPart::getNeighborOf, NeighborPart::getSection, NeighborPart::getPosition)
			.containsExactly(tuple(second.getId(), "Art. 1º (part 1 of 3)", 0),
					tuple(second.getId(), "Art. 1º (part 3 of 3)", 2));
		assertThat(chunks.findNeighborParts(unit(0), List.of(third.getId(), whole.getId()), 1))
			.extracting(NeighborPart::getSection)
			.containsExactly("Art. 1º (part 2 of 3)");
		assertThat(chunks.findNeighborParts(unit(0), List.of(first.getId()), 2))
			.extracting(NeighborPart::getPosition)
			.containsExactly(1, 2);

		DocumentChunkRepository.NearestPassage closest = chunks.findNearestPassages(unit(1), 1).getFirst();
		assertThat(closest.getId()).isEqualTo(second.getId());
		assertThat(closest.getPosition()).isEqualTo(1);
		assertThat(chunks.findHybridPassages(unit(1), "segunda", 1, EVERY_WORD).getFirst().getId())
			.isEqualTo(second.getId());
	}

	/** Hybrid search with every word of the question, full weight and no length compensation. */
	private static final HybridSettings EVERY_WORD = new HybridSettings(50, 60, 1.0, 1.0, 0);

	/**
	 * Uses two registered documents: one active and one still planned.
	 */
	@BeforeEach
	void setUp() {
		active = documents.findByCode("RES_CONJ_1").orElseThrow();
		active.setStatus(DocumentStatus.ACTIVE);
		planned = documents.findByCode("CIRC_4015").orElseThrow();
	}

	/**
	 * Checks that a chunk is saved and read back with the same embedding.
	 */
	@Test
	void savesAndReadsTheEmbedding() {
		float[] embedding = mix(0, 1, 0.6f);
		chunks.save(chunk(active, 0, embedding));
		entityManager.flush();
		entityManager.clear();

		DocumentChunk read = chunks.findByDocumentOrderByPosition(active).getFirst();

		assertThat(read.getEmbedding()).containsExactly(embedding);
		assertThat(read.getSection()).isEqualTo("Art. 1º");
		assertThat(read.getCreatedAt()).isNotNull();
	}

	/**
	 * Checks that the database rejects an embedding of another size. The insert happens on
	 * save, because the database generates the id.
	 */
	@Test
	void rejectsAnEmbeddingOfAnotherSize() {
		DocumentChunk chunk = chunk(active, 0, new float[] { 1, 0, 0 });

		assertThatThrownBy(() -> chunks.save(chunk)).isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("expected 384 dimensions");
	}

	/**
	 * Checks that two chunks cannot have the same position in a document. The insert happens
	 * on save, because the database generates the id.
	 */
	@Test
	void rejectsARepeatedPosition() {
		chunks.save(chunk(active, 0, unit(0)));
		DocumentChunk repeated = chunk(active, 0, unit(1));

		assertThatThrownBy(() -> chunks.save(repeated)).isInstanceOf(DataIntegrityViolationException.class)
			.hasMessageContaining("document_chunk_position_unique");
	}

	/**
	 * Checks that the chunks of a document are read in document order.
	 */
	@Test
	void readsTheChunksInDocumentOrder() {
		chunks.save(chunk(active, 2, unit(2)));
		chunks.save(chunk(active, 0, unit(0)));
		chunks.save(chunk(active, 1, unit(1)));

		assertThat(chunks.findByDocumentOrderByPosition(active)).extracting(DocumentChunk::getPosition)
			.containsExactly(0, 1, 2);
	}

	/**
	 * Checks that deleting the chunks of a document keeps the chunks of the others.
	 */
	@Test
	void deletesOnlyTheChunksOfOneDocument() {
		chunks.save(chunk(active, 0, unit(0)));
		chunks.save(chunk(active, 1, unit(1)));
		chunks.save(chunk(planned, 0, unit(2)));

		int deleted = chunks.deleteByDocument(active);

		assertThat(deleted).isEqualTo(2);
		assertThat(chunks.findAll()).extracting(chunk -> chunk.getDocument().getCode()).containsExactly("CIRC_4015");
	}

	/**
	 * Checks that deleting a document deletes its chunks in the database.
	 */
	@Test
	void deletesTheChunksWithTheirDocument() {
		chunks.saveAndFlush(chunk(planned, 0, unit(0)));
		entityManager.clear();

		jdbc.update("DELETE FROM document WHERE code = 'CIRC_4015'");

		assertThat(jdbc.queryForObject("SELECT count(*) FROM document_chunk", Integer.class)).isZero();
	}

	/**
	 * Checks that the search returns the closest chunks first and ignores documents that are
	 * not active.
	 */
	@Test
	void findsTheClosestChunksOfActiveDocuments() {
		chunks.save(chunk(active, 0, unit(1)));
		chunks.save(chunk(active, 1, mix(0, 1, 0.8f)));
		chunks.save(chunk(active, 2, unit(0)));
		chunks.save(chunk(planned, 0, unit(0)));
		chunks.flush();

		List<DocumentChunk> nearest = chunks.findNearest(unit(0), 2);

		assertThat(nearest).extracting(DocumentChunk::getPosition).containsExactly(2, 1);
		assertThat(nearest).extracting(chunk -> chunk.getDocument().getCode()).containsOnly("RES_CONJ_1");
	}

	/**
	 * Checks that the passages of the active documents come closest first, with their document
	 * and distance, and that there are none when no document is active.
	 */
	@Test
	void findsTheClosestPassagesWithTheirDistance() {
		assertThat(chunks.findNearestPassages(unit(0), 8)).isEmpty();

		chunks.save(chunk(active, 0, unit(1)));
		chunks.save(chunk(active, 1, unit(0)));
		chunks.save(chunk(planned, 0, unit(0)));
		chunks.flush();

		List<DocumentChunkRepository.NearestPassage> nearest = chunks.findNearestPassages(unit(0), 8);

		assertThat(nearest).hasSize(2);
		assertThat(nearest).extracting(DocumentChunkRepository.NearestPassage::getDocumentCode)
			.containsOnly("RES_CONJ_1");
		assertThat(nearest.get(0).getDistance()).isCloseTo(0.0, within(1e-6));
		assertThat(nearest.get(1).getDistance()).isCloseTo(1.0, within(1e-6));
		assertThat(nearest.get(0).getDocumentName()).isNotBlank();
		assertThat(nearest.get(0).getVersion()).isNotBlank();
		assertThat(nearest.get(0).getText()).isNotBlank();
		assertThat(chunks.findNearestPassages(unit(0), 1)).hasSize(1);
	}

	/**
	 * Checks the hybrid search: the keywords are found without accents and joined with OR, a
	 * passage in both lists comes first, the documents that are not active are left out, and
	 * a question of common words keeps the vector list.
	 */
	@Test
	void combinesTheVectorAndTheKeywordSearches() {
		DocumentChunk closest = chunks.save(chunk(active, 0, "Art. 1º", "O cliente deve dar consentimento.", unit(0)));
		DocumentChunk both = chunks.save(chunk(active, 1, "Art. 2º", "As tarifas das contas são informadas.",
				mix(0, 1, 0.8f)));
		DocumentChunk keywordOnly = chunks.save(chunk(active, 2, "Art. 3º", "As transações e as cifras usadas.",
				unit(5)));
		chunks.save(chunk(planned, 0, "Art. 9º", "As tarifas e as transações do documento planejado.", unit(0)));
		chunks.flush();

		List<DocumentChunkRepository.NearestPassage> found = chunks.findHybridPassages(unit(0),
				"Quais tarifas e transacoes?", 8, EVERY_WORD);

		assertThat(found).extracting(DocumentChunkRepository.NearestPassage::getSection)
			.containsExactly(both.getSection(), keywordOnly.getSection(), closest.getSection());
		assertThat(found.get(0).getVectorRank()).isEqualTo(2);
		assertThat(found.get(0).getKeywordRank()).isNotNull();
		assertThat(found.get(1).getVectorRank()).isEqualTo(3);
		assertThat(found.get(1).getKeywordRank()).isNotNull();
		assertThat(found.get(2).getVectorRank()).isEqualTo(1);
		assertThat(found.get(2).getKeywordRank()).isNull();
		assertThat(found.get(2).getDistance()).isCloseTo(0.0, within(1e-6));

		assertThat(chunks.findHybridPassages(unit(0), "o que é?", 8, EVERY_WORD))
			.extracting(DocumentChunkRepository.NearestPassage::getKeywordRank)
			.containsOnlyNulls()
			.hasSize(3);
		assertThat(chunks.findHybridPassages(unit(0), "tarifas", 1, EVERY_WORD)).hasSize(1);
	}

	/**
	 * Checks that the words present in too many passages are not searched, that the weight of
	 * the keyword list changes the order, and that the length compensation runs.
	 */
	@Test
	void leavesOutCommonWordsAndWeighsTheKeywords() {
		DocumentChunk closest = chunks.save(chunk(active, 0, "Art. 1º", "Os dados do cliente.", unit(0)));
		chunks.save(chunk(active, 1, "Art. 2º", "Os dados da conta.", unit(1)));
		DocumentChunk rare = chunks.save(chunk(active, 2, "Art. 3º", "Os dados e as tarifas.", unit(2)));
		chunks.save(chunk(active, 3, "Art. 4º", "Os dados do pagamento.", unit(3)));
		chunks.flush();

		// "dados" is in every passage and "tarifas" in one of four: with at most half, only "tarifas" is searched
		List<DocumentChunkRepository.NearestPassage> rareOnly = chunks.findHybridPassages(unit(0), "dados tarifas", 8,
				new HybridSettings(50, 60, 1.0, 0.5, 1));
		assertThat(rareOnly).filteredOn(found -> found.getKeywordRank() != null)
			.extracting(DocumentChunkRepository.NearestPassage::getSection)
			.containsExactly(rare.getSection());
		assertThat(chunks.findHybridPassages(unit(0), "dados tarifas", 8, EVERY_WORD))
			.filteredOn(found -> found.getKeywordRank() != null)
			.hasSize(4);

		// Weight 1: the passage in both lists comes first; weight 0: the vector list decides alone
		assertThat(rareOnly.getFirst().getSection()).isEqualTo(rare.getSection());
		assertThat(chunks.findHybridPassages(unit(0), "dados tarifas", 8, new HybridSettings(50, 60, 0.0, 0.5, 1))
			.getFirst()
			.getSection()).isEqualTo(closest.getSection());

		// A question without rare words searches no keyword and keeps the vector list
		assertThat(chunks.findHybridPassages(unit(0), "dados", 8, new HybridSettings(50, 60, 1.0, 0.5, 2)))
			.extracting(DocumentChunkRepository.NearestPassage::getKeywordRank)
			.containsOnlyNulls()
			.hasSize(4);
	}

	/**
	 * Checks that the vector search gives the place of each passage and no keyword place.
	 */
	@Test
	void givesThePlacesOfTheVectorSearch() {
		chunks.save(chunk(active, 0, unit(1)));
		chunks.save(chunk(active, 1, unit(0)));
		chunks.flush();

		assertThat(chunks.findNearestPassages(unit(0), 8))
			.extracting(DocumentChunkRepository.NearestPassage::getVectorRank,
					DocumentChunkRepository.NearestPassage::getKeywordRank)
			.containsExactly(tuple(1, null), tuple(2, null));
	}

	/**
	 * Creates a chunk with a section and a text.
	 *
	 * @param document document of the chunk
	 * @param position order of the chunk
	 * @param section section of the chunk
	 * @param text text of the chunk
	 * @param embedding embedding of the chunk
	 * @return the chunk
	 */
	private DocumentChunk chunk(Document document, int position, String section, String text, float[] embedding) {
		return new DocumentChunk(document, position, section, text, 12, embedding);
	}

	/**
	 * Creates a chunk with a fixed text.
	 *
	 * @param document document of the chunk
	 * @param position order of the chunk
	 * @param embedding embedding of the chunk
	 * @return the chunk
	 */
	private DocumentChunk chunk(Document document, int position, float[] embedding) {
		return new DocumentChunk(document, position, "Art. 1º", "O cliente deve dar consentimento.", 12, embedding);
	}

	/**
	 * Creates a vector of length 1 that points to one dimension.
	 *
	 * @param dimension dimension with the value 1
	 * @return the vector
	 */
	private float[] unit(int dimension) {
		float[] vector = new float[DocumentChunk.EMBEDDING_DIMENSIONS];
		vector[dimension] = 1;
		return vector;
	}

	/**
	 * Creates a vector of length 1 between two dimensions.
	 *
	 * @param first first dimension
	 * @param second second dimension
	 * @param weight value of the first dimension, from 0 to 1
	 * @return the vector
	 */
	private float[] mix(int first, int second, float weight) {
		float[] vector = new float[DocumentChunk.EMBEDDING_DIMENSIONS];
		vector[first] = weight;
		vector[second] = (float) Math.sqrt(1 - weight * weight);
		return vector;
	}

}
