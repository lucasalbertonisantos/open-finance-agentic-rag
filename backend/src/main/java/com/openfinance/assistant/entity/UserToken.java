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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A single-use token sent by email to confirm an action. Only its SHA-256 is stored.
 */
@Entity
@Table(name = "user_token")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private AppUser user;

	@Enumerated(EnumType.STRING)
	private TokenPurpose purpose;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(length = 64)
	private String tokenHash;

	/** IP that asked for the token, used to limit requests. */
	private String requesterIp;

	private Instant expiresAt;

	/** When the token was used or replaced, or {@code null}. */
	private Instant usedAt;

	@CreationTimestamp
	@Column(updatable = false)
	private Instant createdAt;

	/**
	 * Creates a token.
	 *
	 * @param user owner of the token
	 * @param purpose action the token confirms
	 * @param tokenHash SHA-256 of the token
	 * @param requesterIp IP that asked for the token
	 * @param expiresAt end of validity
	 */
	public UserToken(AppUser user, TokenPurpose purpose, String tokenHash, String requesterIp, Instant expiresAt) {
		this.user = user;
		this.purpose = purpose;
		this.tokenHash = tokenHash;
		this.requesterIp = requesterIp;
		this.expiresAt = expiresAt;
	}

	/**
	 * Marks the token as used, so it cannot be used again.
	 *
	 * @param now current time
	 */
	public void markUsed(Instant now) {
		this.usedAt = now;
	}

	/**
	 * Checks whether the token can still be used.
	 *
	 * @param now current time
	 * @return {@code true} if it was not used and has not expired
	 */
	public boolean isUsable(Instant now) {
		return usedAt == null && now.isBefore(expiresAt);
	}

}
