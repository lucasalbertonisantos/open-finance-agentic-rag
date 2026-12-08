package com.openfinance.assistant.service;

import java.util.List;

import com.openfinance.assistant.entity.AppUser;
import com.openfinance.assistant.entity.UserRole;
import com.openfinance.assistant.exception.AnswerRefusedException;
import com.openfinance.assistant.exception.ModelChoiceForbiddenException;
import com.openfinance.assistant.exception.ModelUnavailableException;
import com.openfinance.assistant.exception.ServiceLimitReachedException;
import com.openfinance.assistant.exception.UnsupportedModelException;
import com.openfinance.assistant.exception.UsageLimitExceededException;
import com.openfinance.assistant.model.Answer;
import com.openfinance.assistant.model.SearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Answers the questions of the users: checks the limits, chooses the model, finds the passages
 * of the active documents and asks the model. Only answered questions are counted, with the
 * model that answered and the similarity of the closest passage.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionService {

	/** Answer when no document is active, without calling the model. */
	static final String NO_DOCUMENTS = "No document is available to answer questions yet.";

	private final UsageLimitService usage;

	private final ModelSelectionService models;

	private final PassageSearchService search;

	private final AnswerGenerationService generation;

	/**
	 * Answers a question.
	 *
	 * @param userId id of the user
	 * @param ip IP of the request
	 * @param question question of the user
	 * @param requestedModel model chosen by an administrator, or {@code null}
	 * @return the answer, with the model that answered and the citations
	 * @throws ServiceLimitReachedException if the service reached its monthly limit
	 * @throws UsageLimitExceededException if the limit of the user or of the IP was reached
	 * @throws ModelChoiceForbiddenException if a user that is not an administrator chose a model
	 * @throws UnsupportedModelException if the chosen model is not allowed
	 * @throws AnswerRefusedException if the model declined to answer
	 * @throws ModelUnavailableException if the provider failed
	 */
	public Answer ask(long userId, String ip, String question, String requestedModel) {
		AppUser user = usage.checkQuery(userId, ip);
		String model = models.choose(user.getRole() == UserRole.ADMIN, requestedModel);
		SearchResult found = search.search(question);
		if (found.passages().isEmpty()) {
			return new Answer(NO_DOCUMENTS, null, List.of(), false, null);
		}
		Answer answer = generation.answer(question, found.passages(), model);
		log.info("Question answered by {}; similarity of the closest passage {}", answer.model(),
				found.bestSimilarity());
		usage.recordQuery(userId, ip, answer.model(), found.bestSimilarity());
		return answer;
	}

}
