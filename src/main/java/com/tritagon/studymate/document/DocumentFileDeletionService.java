package com.tritagon.studymate.document;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class DocumentFileDeletionService {

	private static final Logger logger = LoggerFactory.getLogger(DocumentFileDeletionService.class);
	private final JdbcTemplate jdbcTemplate;
	private final LocalDocumentStorage storage;
	private final TransactionTemplate cleanupTransaction;

	public DocumentFileDeletionService(JdbcTemplate jdbcTemplate, LocalDocumentStorage storage,
			PlatformTransactionManager transactionManager) {
		this.jdbcTemplate = jdbcTemplate;
		this.storage = storage;
		this.cleanupTransaction = new TransactionTemplate(transactionManager);
		this.cleanupTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	public void queueAfterCommit(List<String> storagePaths) {
		if (storagePaths.isEmpty()) return;
		List<String> paths = List.copyOf(storagePaths);
		if (!TransactionSynchronizationManager.isActualTransactionActive()
				|| !TransactionSynchronizationManager.isSynchronizationActive()) {
			throw new IllegalStateException("Document file deletion requires an active transaction.");
		}
		for (String storagePath : paths) {
			jdbcTemplate.update("INSERT INTO document_file_deletions (storage_path) VALUES (?)", storagePath);
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				paths.forEach(DocumentFileDeletionService.this::tryDelete);
			}
		});
	}

	public void deleteIfRolledBack(String storagePath) {
		if (!TransactionSynchronizationManager.isActualTransactionActive()
				|| !TransactionSynchronizationManager.isSynchronizationActive()) {
			throw new IllegalStateException("Upload cleanup requires an active transaction.");
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK) {
					deleteRolledBackUpload(storagePath);
				} else if (status == STATUS_UNKNOWN) {
					logger.warn("Upload transaction outcome is unknown; retaining file {}", storagePath);
				}
			}
		});
	}

	@EventListener(ApplicationReadyEvent.class)
	@Scheduled(initialDelayString = "${studymate.storage.deletion-retry-ms:600000}",
			fixedDelayString = "${studymate.storage.deletion-retry-ms:600000}")
	public void retryPending() {
		jdbcTemplate.queryForList("SELECT storage_path FROM document_file_deletions ORDER BY id", String.class)
				.forEach(this::tryDelete);
	}

	private void tryDelete(String storagePath) {
		try {
			storage.delete(storagePath);
			cleanupTransaction.executeWithoutResult(status -> jdbcTemplate.update(
					"DELETE FROM document_file_deletions WHERE storage_path = ?", storagePath));
		} catch (RuntimeException exception) {
			logger.warn("Document file cleanup will be retried for {}: {}", storagePath, exception.getMessage());
		}
	}

	private void deleteRolledBackUpload(String storagePath) {
		try {
			storage.delete(storagePath);
		} catch (RuntimeException exception) {
			try {
				cleanupTransaction.executeWithoutResult(status -> jdbcTemplate.update(
						"INSERT INTO document_file_deletions (storage_path) VALUES (?)", storagePath));
			} catch (RuntimeException queueFailure) {
				exception.addSuppressed(queueFailure);
			}
			logger.error("Could not remove file from rolled-back upload: {}", storagePath, exception);
		}
	}
}
