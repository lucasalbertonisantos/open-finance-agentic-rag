package com.openfinance.assistant.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * A document covered by the assistant and the state of its source. Lombok generates the
 * getters, the setters and the constructor required by JPA.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Document {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Setter(AccessLevel.NONE)
	private Long id;

	/** Identifies the document and selects its implementation. */
	@Setter(AccessLevel.NONE)
	private String code;

	private String name;

	private String description;

	private String downloadUrl;

	/** Where to find out whether there is a newer version. */
	private String checkUrl;

	private String version;

	/** Original publication, or release date of the version for manuals and APIs. */
	private LocalDate publishedAt;

	/** Publication of the latest amendment included in the version. */
	private LocalDate amendedAt;

	/** Date the version became mandatory, empty when not confirmed. */
	private LocalDate effectiveAt;

	/** SHA-256 of the downloaded content. */
	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(length = 64)
	private String contentHash;

	private String extractedText;

	@Enumerated(EnumType.STRING)
	private DocumentStatus status;

	/** Consecutive 404 or 410 responses from the source. */
	private int failedChecks;

	private Instant lastCheckedAt;

	@CreationTimestamp
	@Column(updatable = false)
	@Setter(AccessLevel.NONE)
	private Instant createdAt;

	@UpdateTimestamp
	@Setter(AccessLevel.NONE)
	private Instant updatedAt;

	private Instant deactivatedAt;

}
