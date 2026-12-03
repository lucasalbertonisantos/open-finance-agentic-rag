package com.openfinance.assistant.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.openfinance.assistant.entity.ReleaseScope;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link QueryCapacity}.
 */
class QueryCapacityTest {

	private static final UsagePeriod DECEMBER = new UsagePeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1));

	/**
	 * Checks who is blocked for each number of questions and release.
	 *
	 * @param used questions of the month
	 * @param release who can ask after the limit
	 * @param blocksUsers whether users are blocked
	 * @param blocksAdmins whether administrators are blocked
	 */
	@ParameterizedTest
	@CsvSource({ "1499, NONE, false, false", "1500, NONE, true, true", "1500, ADMIN, true, false",
			"1700, ALL, false, false" })
	void blocksOnlyWhoWasNotReleased(long used, ReleaseScope release, boolean blocksUsers, boolean blocksAdmins) {
		QueryCapacity capacity = new QueryCapacity(DECEMBER, used, 1500, release);

		assertThat(capacity.blocks(false)).isEqualTo(blocksUsers);
		assertThat(capacity.blocks(true)).isEqualTo(blocksAdmins);
	}

}
