package com.openfinance.assistant.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import com.openfinance.assistant.config.SecurityConfig;
import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.exception.DocumentDownloadException;
import com.openfinance.assistant.exception.DocumentNotFoundException;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.exception.InvalidDocumentStateException;
import com.openfinance.assistant.model.DocumentOverview;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.model.IngestionReport;
import com.openfinance.assistant.model.IngestionStep;
import com.openfinance.assistant.service.DocumentManagementService;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.utils.JwtUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Tests of {@link DocumentController} and {@link ApiExceptionHandler}, with only the web layer
 * of Spring, the real security rules and a mocked service. They need no database.
 */
@WebMvcTest(DocumentController.class)
@Import({ SecurityConfig.class, JwtUtils.class })
@ActiveProfiles("test")
class DocumentControllerTest {

	private static final String CODE = "RES_CONJ_1";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private DocumentManagementService management;

	@MockitoBean
	private UsageLimitService usage;

	/**
	 * Checks that the documents need a token with the administrator role.
	 */
	@Test
	void requiresTheAdministratorRole() throws Exception {
		mvc.perform(get("/api/documents")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/documents").with(jwt().jwt(token -> token.subject("7"))))
			.andExpect(status().isForbidden());
		mvc.perform(post("/api/documents/{code}/ingest", CODE)
			.with(jwt().jwt(token -> token.subject("7")).authorities(new SimpleGrantedAuthority("ROLE_USER"))))
			.andExpect(status().isForbidden());
	}

	/**
	 * Checks that the documents are listed with their status and number of chunks.
	 */
	@Test
	void listsTheDocuments() throws Exception {
		Document planned = document(DocumentStatus.PLANNED);
		when(management.list()).thenReturn(List.of(new DocumentOverview(planned, 97)));

		mvc.perform(get("/api/documents").with(admin()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].code").value(CODE))
			.andExpect(jsonPath("$[0].status").value("PLANNED"))
			.andExpect(jsonPath("$[0].publishedAt").value("2020-05-05"))
			.andExpect(jsonPath("$[0].chunks").value(97));
	}

	/**
	 * Checks that an ingestion returns its outcome and number of saved chunks.
	 */
	@Test
	void ingestsADocument() throws Exception {
		when(management.ingest(CODE)).thenReturn(new IngestionReport(CODE, IngestionOutcome.STORED, 97));

		mvc.perform(post("/api/documents/{code}/ingest", CODE).with(admin()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.outcome").value("STORED"))
			.andExpect(jsonPath("$.savedChunks").value(97));
	}

	/**
	 * Checks that an approval returns the active document.
	 */
	@Test
	void approvesADocument() throws Exception {
		Document active = document(DocumentStatus.ACTIVE);
		when(management.approve(CODE)).thenReturn(new DocumentOverview(active, 97));

		mvc.perform(post("/api/documents/{code}/approve", CODE).with(admin()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	/**
	 * Checks that an unknown document answers 404.
	 */
	@Test
	void answersNotFoundForAnUnknownDocument() throws Exception {
		when(management.approve("UNKNOWN")).thenThrow(new DocumentNotFoundException("UNKNOWN"));

		mvc.perform(post("/api/documents/{code}/approve", "UNKNOWN").with(admin()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.error").value("DOCUMENT_NOT_FOUND"))
			.andExpect(jsonPath("$.document").value("UNKNOWN"));
	}

	/**
	 * Checks that approving a deactivated document answers 409.
	 */
	@Test
	void answersConflictForAnOperationNotAllowed() throws Exception {
		when(management.approve(CODE))
			.thenThrow(new InvalidDocumentStateException(CODE, "a deactivated document cannot be approved"));

		mvc.perform(post("/api/documents/{code}/approve", CODE).with(admin()))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.error").value("INVALID_DOCUMENT_STATE"))
			.andExpect(jsonPath("$.message").value("Document RES_CONJ_1: a deactivated document cannot be approved"));
	}

	/**
	 * Checks that a failure of the official source answers 502, with the step that failed.
	 */
	@Test
	void answersBadGatewayWhenTheSourceFails() throws Exception {
		when(management.ingest(CODE)).thenThrow(new IngestionException(CODE, IngestionStep.DOWNLOAD,
				new DocumentDownloadException("Source answered 503", false, null)));

		mvc.perform(post("/api/documents/{code}/ingest", CODE).with(admin()))
			.andExpect(status().isBadGateway())
			.andExpect(jsonPath("$.error").value("INGESTION_FAILED"))
			.andExpect(jsonPath("$.step").value("DOWNLOAD"))
			.andExpect(jsonPath("$.message").value(
					"Ingestion of RES_CONJ_1 failed at step DOWNLOAD (downloading the file): Source answered 503"));
	}

	/**
	 * Checks that a failure in another step answers 500, with the step that failed.
	 */
	@Test
	void answersServerErrorWhenAnotherStepFails() throws Exception {
		when(management.ingest(CODE))
			.thenThrow(new IngestionException(CODE, IngestionStep.EMBED, new IllegalStateException("Model failed")));

		mvc.perform(post("/api/documents/{code}/ingest", CODE).with(admin()))
			.andExpect(status().isInternalServerError())
			.andExpect(jsonPath("$.step").value("EMBED"));
	}

	/**
	 * Authenticates as an administrator.
	 *
	 * @return the request processor
	 */
	private static RequestPostProcessor admin() {
		return jwt().jwt(token -> token.subject("1")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
	}

	/**
	 * Creates a document with the given status.
	 *
	 * @param status status of the document
	 * @return the document
	 */
	private Document document(DocumentStatus status) {
		Document document = mock(Document.class);
		when(document.getCode()).thenReturn(CODE);
		when(document.getName()).thenReturn("Resolução Conjunta nº 1/2020");
		when(document.getStatus()).thenReturn(status);
		when(document.getVersion()).thenReturn("v10");
		when(document.getPublishedAt()).thenReturn(LocalDate.of(2020, 5, 5));
		return document;
	}

}
