package com.openfinance.assistant.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A user of the API. The email identifies the user and never changes.
 */
@Entity
@Table(name = "app_user")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Setter(AccessLevel.NONE)
	private Long id;

	/** Unique and unchangeable, in lower case. */
	@Setter(AccessLevel.NONE)
	private String email;

	private String name;

	private LocalDate birthDate;

	/** BCrypt hash of the generated password; empty until the account is activated. */
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	private UserRole role;

	@Enumerated(EnumType.STRING)
	private UserStatus status;

	/** First registration; the monthly usage periods start on this day. */
	@CreationTimestamp
	@Column(updatable = false)
	@Setter(AccessLevel.NONE)
	private Instant createdAt;

	@UpdateTimestamp
	@Setter(AccessLevel.NONE)
	private Instant updatedAt;

	/** Logical deletion, or {@code null}. */
	private Instant deletedAt;

	/**
	 * Creates a pending user.
	 *
	 * @param email email, stored in lower case
	 * @param name name of the user
	 * @param birthDate date of birth
	 */
	public AppUser(String email, String name, LocalDate birthDate) {
		this.email = normalizeEmail(email);
		this.name = name;
		this.birthDate = birthDate;
		this.role = UserRole.USER;
		this.status = UserStatus.PENDING;
	}

	/**
	 * Puts an email in the form it is stored: without surrounding spaces and in lower case.
	 *
	 * @param email email as typed
	 * @return the normalized email
	 */
	public static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

}
