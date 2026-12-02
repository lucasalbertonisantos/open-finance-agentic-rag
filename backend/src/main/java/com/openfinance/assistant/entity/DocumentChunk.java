package com.openfinance.assistant.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Array;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A passage of a document with its embedding, used to find the sources of an answer. Chunks
 * are not changed after they are created: a new version of a document replaces all of them.
 */
@Entity
@Table(name = "document_chunk")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DocumentChunk {

	/** Number of values of an embedding of multilingual-e5-small. */
	public static final int EMBEDDING_DIMENSIONS = 384;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "document_id")
	private Document document;

	/** Order of the chunk in its document, starting at 0. */
	private int position;

	/** Label used in citations, such as {@code Art. 38 (part 2 of 4)}. */
	private String section;

	private String text;

	/** Tokens of the embedded text, counted by the tokenizer of the model. */
	private int tokenCount;

	/** Normalized embedding of the chunk. */
	@JdbcTypeCode(SqlTypes.VECTOR)
	@Array(length = EMBEDDING_DIMENSIONS)
	private float[] embedding;

	@CreationTimestamp
	@Column(updatable = false)
	private Instant createdAt;

	/**
	 * Creates a chunk.
	 *
	 * @param document document the chunk belongs to
	 * @param position order of the chunk in its document, starting at 0
	 * @param section label used in citations
	 * @param text text of the chunk
	 * @param tokenCount tokens of the embedded text
	 * @param embedding normalized embedding with {@value #EMBEDDING_DIMENSIONS} values
	 */
	public DocumentChunk(Document document, int position, String section, String text, int tokenCount,
			float[] embedding) {
		this.document = document;
		this.position = position;
		this.section = section;
		this.text = text;
		this.tokenCount = tokenCount;
		this.embedding = embedding;
	}

}
