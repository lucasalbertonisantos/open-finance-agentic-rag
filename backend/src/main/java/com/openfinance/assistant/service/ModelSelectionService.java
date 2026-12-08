package com.openfinance.assistant.service;

import java.time.Clock;
import java.time.LocalDate;

import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.config.AnswerProperties.ModelTier;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.exception.ModelChoiceForbiddenException;
import com.openfinance.assistant.exception.UnsupportedModelException;
import com.openfinance.assistant.model.UsagePeriod;
import com.openfinance.assistant.repository.ApiUsageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chooses the model of each question. The questions of the month of all users, without the
 * administrators, go through the configured tiers: by default the first one goes to Claude Opus,
 * the next five to Claude Sonnet and the rest to Claude Haiku. An administrator can choose any
 * allowed model instead; without a choice, the configured model of administrators answers, the
 * cheapest by default.
 */
@Service
@RequiredArgsConstructor
public class ModelSelectionService {

	private final ApiUsageRepository usage;

	private final AnswerProperties properties;

	private final Clock clock;

	/**
	 * Chooses the model of a question.
	 *
	 * @param admin whether the user is an administrator
	 * @param requested model chosen in the request, or {@code null}
	 * @return the id of the model
	 * @throws ModelChoiceForbiddenException if a user that is not an administrator chose a model
	 * @throws UnsupportedModelException if the chosen model is not allowed
	 */
	@Transactional(readOnly = true)
	public String choose(boolean admin, String requested) {
		if (requested != null && !requested.isBlank()) {
			if (!admin) {
				throw new ModelChoiceForbiddenException("Only administrators can choose the model");
			}
			if (!properties.allowedModels().contains(requested)) {
				throw new UnsupportedModelException(
						"Model " + requested + " is not allowed; use one of " + properties.allowedModels());
			}
			return requested;
		}
		if (admin) {
			return properties.adminModel();
		}
		long asked = usage.countByKindAndCreatedAtGreaterThanEqualAndUserRoleNot(UsageKind.QUERY,
				UsagePeriod.containing(LocalDate.now(clock)).startInstant(), UserRole.ADMIN);
		return tierFor(asked);
	}

	/**
	 * Finds the model of the tier that contains a question.
	 *
	 * @param asked questions of the month before this one
	 * @return the model of the tier
	 */
	private String tierFor(long asked) {
		long end = 0;
		for (ModelTier tier : properties.tiers()) {
			if (tier.questions() == null) {
				return tier.model();
			}
			end += tier.questions();
			if (asked < end) {
				return tier.model();
			}
		}
		return properties.tiers().getLast().model();
	}

}
