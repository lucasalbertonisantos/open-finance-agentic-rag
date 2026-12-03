package com.openfinance.assistant.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/**
 * A successful API call, counted for the monthly limits.
 */
@Entity
@Table(name = "api_usage")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiUsage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private AppUser user;

	@Enumerated(EnumType.STRING)
	private UsageKind kind;

	/** IP of the call; personal data, removed with the user. */
	private String ip;

	/** Model that answered a question, or {@code null} for the other APIs. */
	private String model;

	/** Similarity between a question and its closest passage, or {@code null}. */
	private Double bestSimilarity;

	@Column(updatable = false)
	private Instant createdAt;

	/**
	 * Records a call.
	 *
	 * @param user user that made the call
	 * @param kind kind of call
	 * @param ip IP of the call
	 * @param model model that answered a question, or {@code null}
	 * @param bestSimilarity similarity between a question and its closest passage, or
	 *        {@code null}
	 * @param createdAt time of the call
	 */
	public ApiUsage(AppUser user, UsageKind kind, String ip, String model, Double bestSimilarity,
			Instant createdAt) {
		this.user = user;
		this.kind = kind;
		this.ip = ip;
		this.model = model;
		this.bestSimilarity = bestSimilarity;
		this.createdAt = createdAt;
	}

}
