package com.openfinance.assistant.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.openfinance.assistant.entity.Document;
import com.openfinance.assistant.entity.DocumentStatus;
import com.openfinance.assistant.exception.IngestionException;
import com.openfinance.assistant.model.IngestionOutcome;
import com.openfinance.assistant.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Checks every document for updates on a schedule, set by
 * {@code openfinance.ingestion.cron} (UTC). Deactivated documents are not checked. A failure
 * in one document is logged and does not stop the others.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentUpdateScheduler {

	private final DocumentRepository documents;

	private final DocumentUpdateService updates;

	/**
	 * Runs the scheduled check.
	 */
	@Scheduled(cron = "${openfinance.ingestion.cron}", zone = "UTC")
	public void updateAll() {
		runAll();
	}

	/**
	 * Updates every document that is not deactivated and logs a summary.
	 *
	 * @return how many documents had each outcome, and how many failed
	 */
	public UpdateSummary runAll() {
		List<Document> toCheck = documents.findAll(Sort.by("id"))
			.stream()
			.filter(document -> document.getStatus() != DocumentStatus.DEACTIVATED)
			.toList();
		Map<IngestionOutcome, Integer> outcomes = new EnumMap<>(IngestionOutcome.class);
		int failed = 0;
		for (Document document : toCheck) {
			try {
				IngestionOutcome outcome = updates.update(document.getCode()).outcome();
				outcomes.merge(outcome, 1, Integer::sum);
			}
			catch (IngestionException ex) {
				failed++;
				log.error(ex.getMessage(), ex);
			}
		}
		UpdateSummary summary = new UpdateSummary(toCheck.size(), outcomes, failed);
		log.info("Scheduled update: {} checked, outcomes {}, {} failed", summary.checked(), summary.outcomes(),
				summary.failed());
		return summary;
	}

	/**
	 * Result of a scheduled update.
	 *
	 * @param checked number of documents checked
	 * @param outcomes number of documents with each outcome
	 * @param failed number of documents whose update failed
	 */
	public record UpdateSummary(int checked, Map<IngestionOutcome, Integer> outcomes, int failed) {
	}

}
