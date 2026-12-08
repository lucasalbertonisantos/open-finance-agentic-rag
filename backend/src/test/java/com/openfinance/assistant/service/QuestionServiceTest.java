package com.openfinance.assistant.service;

import static com.openfinance.assistant.AnswerFixtures.CONSENT;
import static com.openfinance.assistant.AnswerFixtures.HAIKU;
import static com.openfinance.assistant.AnswerFixtures.OPUS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import com.openfinance.assistant.UserFixtures;
import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.entity.UserStatus;
import com.openfinance.assistant.exception.AnswerRefusedException;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.model.Answer;
import com.openfinance.assistant.model.AnswerCitation;
import com.openfinance.assistant.model.ScoredPassage;
import com.openfinance.assistant.model.SearchResult;
import com.openfinance.assistant.model.TokenUsage;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link QuestionService}.
 */
class QuestionServiceTest {

	private static final String IP = "203.0.113.5";

	private static final String QUESTION = "Qual o prazo de validade de um consentimento?";

	private final UsageLimitService usage = mock(UsageLimitService.class);

	private final ModelSelectionService models = mock(ModelSelectionService.class);

	private final PassageSearchService search = mock(PassageSearchService.class);

	private final AnswerGenerationService generation = mock(AnswerGenerationService.class);

	private final QuestionService service = new QuestionService(usage, models, search, generation);

	private final AppUser user = UserFixtures.user(UserStatus.ACTIVE);

	/**
	 * Checks that an answered question is counted with the model that answered and the
	 * similarity of the closest passage.
	 */
	@Test
	void answersAndCountsTheQuestion() {
		when(usage.checkQuery(7, IP)).thenReturn(user);
		when(models.choose(false, null)).thenReturn(OPUS);
		when(search.search(QUESTION)).thenReturn(new SearchResult(List.of(new ScoredPassage(CONSENT, 0.86))));
		Answer answer = new Answer("O prazo deve ser compatível.", OPUS,
				List.of(new AnswerCitation(CONSENT, "prazo de validade")), false, new TokenUsage(1200, 300));
		when(generation.answer(QUESTION, List.of(CONSENT), OPUS)).thenReturn(answer);

		assertThat(service.ask(7, IP, QUESTION, null)).isEqualTo(answer);

		verify(usage).recordQuery(7, IP, OPUS, 0.86);
	}

	/**
	 * Checks that the model chosen by an administrator is checked as an administrator choice.
	 */
	@Test
	void passesTheChoiceOfAnAdministrator() {
		user.setRole(UserRole.ADMIN);
		when(usage.checkQuery(7, IP)).thenReturn(user);
		when(models.choose(true, HAIKU)).thenReturn(HAIKU);
		when(search.search(QUESTION)).thenReturn(new SearchResult(List.of(new ScoredPassage(CONSENT, 0.86))));
		when(generation.answer(QUESTION, List.of(CONSENT), HAIKU))
			.thenReturn(new Answer("Resposta.", HAIKU, List.of(), false, null));

		assertThat(service.ask(7, IP, QUESTION, HAIKU).model()).isEqualTo(HAIKU);
	}

	/**
	 * Checks that, without active documents, the model is not called and nothing is counted.
	 */
	@Test
	void answersWithoutTheModelWhenNoDocumentIsActive() {
		when(usage.checkQuery(7, IP)).thenReturn(user);
		when(models.choose(false, null)).thenReturn(OPUS);
		when(search.search(QUESTION)).thenReturn(new SearchResult(List.of()));

		Answer answer = service.ask(7, IP, QUESTION, null);

		assertThat(answer).isEqualTo(new Answer(QuestionService.NO_DOCUMENTS, null, List.of(), false, null));
		verifyNoInteractions(generation);
		verify(usage, never()).recordQuery(anyLong(), anyString(), anyString(), anyDouble());
	}

	/**
	 * Checks that a blocked or refused question is not counted.
	 */
	@Test
	void doesNotCountFailedQuestions() {
		when(usage.checkQuery(7, IP)).thenThrow(new ServiceLimitReachedException("blocked"));
		assertThatThrownBy(() -> service.ask(7, IP, QUESTION, null)).isInstanceOf(ServiceLimitReachedException.class);
		verifyNoInteractions(search, generation);

		AppUser other = UserFixtures.user(UserStatus.ACTIVE);
		when(usage.checkQuery(8, IP)).thenReturn(other);
		when(models.choose(false, null)).thenReturn(OPUS);
		when(search.search(QUESTION)).thenReturn(new SearchResult(List.of(new ScoredPassage(CONSENT, 0.86))));
		when(generation.answer(any(), any(), any())).thenThrow(new AnswerRefusedException("refused"));
		assertThatThrownBy(() -> service.ask(8, IP, QUESTION, null)).isInstanceOf(AnswerRefusedException.class);

		verify(usage, never()).recordQuery(anyLong(), anyString(), anyString(), anyDouble());
	}

}
