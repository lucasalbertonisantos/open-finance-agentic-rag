package com.openfinance.assistant.service;

import static com.openfinance.assistant.AnswerFixtures.HAIKU;
import static com.openfinance.assistant.AnswerFixtures.OPUS;
import static com.openfinance.assistant.AnswerFixtures.SONNET;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import com.openfinance.assistant.AnswerFixtures;
import com.openfinance.assistant.config.AnswerProperties;
import com.openfinance.assistant.config.AnswerProperties.ModelTier;
import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.exception.ModelChoiceForbiddenException;
import com.openfinance.assistant.exception.UnsupportedModelException;
import com.openfinance.assistant.repository.ApiUsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link ModelSelectionService}.
 */
class ModelSelectionServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");

	private static final Instant MONTH_START = Instant.parse("2026-12-01T00:00:00Z");

	private final ApiUsageRepository usage = mock(ApiUsageRepository.class);

	private final ModelSelectionService service = new ModelSelectionService(usage, AnswerFixtures.properties(),
			Clock.fixed(NOW, ZoneOffset.UTC));

	/**
	 * Checks the tiers: the first question of the month goes to Opus, the next five to Sonnet
	 * and the rest to Haiku.
	 *
	 * @param asked questions of the month before this one
	 * @param model expected model
	 */
	@ParameterizedTest
	@CsvSource({ "0, claude-opus-5-5", "1, claude-sonnet-5-5", "5, claude-sonnet-5-5", "6, claude-haiku-5-5",
			"1400, claude-haiku-5-5" })
	void followsTheTiersOfTheMonth(long asked, String model) {
		when(usage.countByKindAndCreatedAtGreaterThanEqualAndUserRoleNot(UsageKind.QUERY, MONTH_START,
				UserRole.ADMIN))
			.thenReturn(asked);

		assertThat(service.choose(false, null)).isEqualTo(model);
		assertThat(service.choose(false, " ")).isEqualTo(model);
	}

	/**
	 * Checks that an administrator who does not choose gets the model of administrators, the
	 * cheapest, whatever the tier of the month.
	 */
	@Test
	void givesAdministratorsTheirModelWithoutAChoice() {
		assertThat(service.choose(true, null)).isEqualTo(HAIKU);
		assertThat(service.choose(true, " ")).isEqualTo(HAIKU);
		verifyNoInteractions(usage);
	}

	/**
	 * Checks that the last tier answers the rest even when it has a limit.
	 */
	@Test
	void usesTheLastTierAfterEveryLimit() {
		AnswerProperties limited = new AnswerProperties(List.of(new ModelTier(OPUS, 1), new ModelTier(SONNET, 2)),
				List.of(OPUS, SONNET), SONNET, 8, 4096, "medium");
		when(usage.countByKindAndCreatedAtGreaterThanEqualAndUserRoleNot(UsageKind.QUERY, MONTH_START,
				UserRole.ADMIN))
			.thenReturn(10L);

		assertThat(new ModelSelectionService(usage, limited, Clock.fixed(NOW, ZoneOffset.UTC)).choose(false, null))
			.isEqualTo(SONNET);
	}

	/**
	 * Checks that only administrators choose the model, and only an allowed one.
	 */
	@Test
	void letsOnlyAdministratorsChooseAnAllowedModel() {
		assertThat(service.choose(true, HAIKU)).isEqualTo(HAIKU);
		assertThatThrownBy(() -> service.choose(false, HAIKU)).isInstanceOf(ModelChoiceForbiddenException.class)
			.hasMessage("Only administrators can choose the model");
		assertThatThrownBy(() -> service.choose(true, "gpt-5")).isInstanceOf(UnsupportedModelException.class)
			.hasMessageContaining("gpt-5 is not allowed");
		verifyNoInteractions(usage);
	}

}
