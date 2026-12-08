package com.openfinance.assistant.controller;

import com.openfinance.assistant.dto.AnswerResponse;
import com.openfinance.assistant.dto.QuestionRequest;
import com.openfinance.assistant.service.QuestionService;
import com.openfinance.assistant.utils.JwtUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Questions to the assistant, answered by Claude from the active documents.
 */
@Tag(name = "Questions", description = "Questions answered from the Open Finance Brasil documents")
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

	private final QuestionService questions;

	private final JwtUtils jwtUtils;

	/**
	 * Answers a question.
	 *
	 * @param jwt access token
	 * @param body question and, for administrators, the model
	 * @param request current request, for the IP
	 * @return the answer, the model that answered and the citations; for administrators, also
	 *         the tokens used
	 */
	@Operation(summary = "Ask a question",
			description = "Answers from the passages of the active documents, citing them. The response always tells "
					+ "the model that answered. Only administrators can choose the model.")
	@PostMapping
	public AnswerResponse ask(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody QuestionRequest body,
			HttpServletRequest request) {
		return AnswerResponse.of(questions.ask(jwtUtils.userId(jwt), request.getRemoteAddr(), body.question(),
				body.model()), jwtUtils.isAdmin(jwt));
	}

}
