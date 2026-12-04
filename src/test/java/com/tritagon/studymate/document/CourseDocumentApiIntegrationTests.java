package com.tritagon.studymate.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import org.apache.poi.xwpf.usermodel.XWPFDocument;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CourseDocumentApiIntegrationTests {

	private static final Path STORAGE_ROOT = Path.of("target", "document-api-test-storage").toAbsolutePath().normalize();
	private static final long OWNER_ID = 101;
	private static final long OTHER_USER_ID = 202;
	private static final long COURSE_ID = 1001;
	private static final long SECOND_COURSE_ID = 1002;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private DocumentFileDeletionService fileDeletionService;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Autowired
	private CourseDocumentService documentService;

	@DynamicPropertySource
	static void storageProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", () -> "jdbc:h2:mem:document-api;MODE=PostgreSQL;"
				+ "DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;"
				+ "DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
		registry.add("studymate.storage.local-root", STORAGE_ROOT::toString);
	}

	@BeforeEach
	void setUp() throws IOException {
		jdbc.update("DELETE FROM documents");
		jdbc.update("DELETE FROM courses");
		jdbc.update("DELETE FROM users");
		clearStorage();

		jdbc.update("INSERT INTO users (id, email, password_hash, display_name) VALUES (?, ?, ?, ?)",
				OWNER_ID, "owner@example.com", "hash", "Owner");
		jdbc.update("INSERT INTO users (id, email, password_hash, display_name) VALUES (?, ?, ?, ?)",
				OTHER_USER_ID, "other@example.com", "hash", "Other");
		jdbc.update("INSERT INTO courses (id, owner_id, name, code) VALUES (?, ?, ?, ?)",
				COURSE_ID, OWNER_ID, "Software Architecture", "SWA301");
	}

	@AfterAll
	static void cleanUpStorage() throws IOException {
		clearStorage();
	}

	@Test
	void ownerCanUploadListGetAndDeleteDocument() throws Exception {
		MockMultipartFile file = new MockMultipartFile(
				"file",
				"C:\\fakepath\\chapter-05.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("Software architecture uses clear boundaries between components."));

		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern(
						"/api/v1/courses/" + COURSE_ID + "/documents/\\d+")))
				.andExpect(jsonPath("$.courseId").value(COURSE_ID))
				.andExpect(jsonPath("$.fileName").value("chapter-05.docx"))
				.andExpect(jsonPath("$.contentType").value("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
				.andExpect(jsonPath("$.processingStatus").value("READY"))
				.andExpect(jsonPath("$.storagePath").doesNotExist())
				.andReturn();

		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		String storagePath = jdbc.queryForObject(
				"SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);
		Path storedFile = STORAGE_ROOT.resolve(storagePath).normalize();
		assertThat(storedFile).startsWith(STORAGE_ROOT);
		assertThat(storedFile).exists();

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents/{documentId}/preview", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.documentId").value(documentId))
				.andExpect(jsonPath("$.processingStatus").value("READY"))
				.andExpect(jsonPath("$.chunkCount").value(1))
				.andExpect(jsonPath("$.excerpts[0]").value(org.hamcrest.Matchers.containsString("Software architecture")));

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(documentId));

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents/{documentId}", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fileName").value("chapter-05.docx"));

		mockMvc.perform(delete("/api/v1/courses/{courseId}/documents/{documentId}", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isNoContent());

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents", Integer.class)).isZero();
		assertThat(storedFile).doesNotExist();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();
	}

	@Test
	void deletingCourseAlsoRemovesItsDocumentFile() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "course-notes.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("This course document should be removed with its course."));
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file).header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated()).andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);
		Path storedFile = STORAGE_ROOT.resolve(storagePath);
		assertThat(storedFile).exists();

		mockMvc.perform(delete("/api/v1/courses/{courseId}", COURSE_ID).header("X-User-Id", OWNER_ID))
				.andExpect(status().isNoContent());

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE id = ?", Integer.class, documentId)).isZero();
		assertThat(storedFile).doesNotExist();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();
	}

	@Test
	void failedFileCleanupIsRetriedAfterDatabaseDeletion() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "retry.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("A stored document used to test file cleanup retries."));
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file).header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated()).andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);
		Path storedFile = STORAGE_ROOT.resolve(storagePath);
		Files.delete(storedFile);
		Files.createDirectory(storedFile);
		Path blocker = storedFile.resolve("blocker.txt");
		Files.writeString(blocker, "keep directory nonempty");

		mockMvc.perform(delete("/api/v1/courses/{courseId}/documents/{documentId}", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isNoContent());
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE id = ?", Integer.class, documentId)).isZero();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isEqualTo(1);
		assertThat(storedFile).exists();

		Files.delete(blocker);
		fileDeletionService.retryPending();
		assertThat(storedFile).doesNotExist();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();
	}

	@Test
	void rolledBackDocumentDeletionKeepsFileAndMetadata() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "rollback.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("A document that must remain after a rolled-back delete."));
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file).header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated()).andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);
		Path storedFile = STORAGE_ROOT.resolve(storagePath);

		new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
			jdbc.update("DELETE FROM documents WHERE id = ?", documentId);
			fileDeletionService.queueAfterCommit(List.of(storagePath));
			status.setRollbackOnly();
		});

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE id = ?", Integer.class, documentId)).isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();
		assertThat(storedFile).exists();
	}

	@Test
	void rolledBackUploadRemovesNewlyStoredFile() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "rollback-upload.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("A document whose upload transaction will be rolled back."));
		AtomicReference<Path> storedFile = new AtomicReference<>();

		new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
			CourseDocumentResponse uploaded = documentService.upload(OWNER_ID, COURSE_ID, file);
			String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?",
					String.class, uploaded.id());
			storedFile.set(STORAGE_ROOT.resolve(storagePath));
			assertThat(storedFile.get()).exists();
			status.setRollbackOnly();
		});

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents", Integer.class)).isZero();
		assertThat(storedFile.get()).doesNotExist();
	}

	@Test
	void failedRollbackCleanupRemainsQueuedForRetry() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "rollback-retry.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("A document whose rollback cleanup will need a retry."));
		AtomicReference<Path> storedFile = new AtomicReference<>();
		AtomicReference<Path> blocker = new AtomicReference<>();

		new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
			CourseDocumentResponse uploaded = documentService.upload(OWNER_ID, COURSE_ID, file);
			String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?",
					String.class, uploaded.id());
			storedFile.set(STORAGE_ROOT.resolve(storagePath));
			try {
				Files.delete(storedFile.get());
				Files.createDirectory(storedFile.get());
				blocker.set(storedFile.get().resolve("blocker.txt"));
				Files.writeString(blocker.get(), "keep directory nonempty");
			} catch (IOException exception) {
				throw new IllegalStateException(exception);
			}
			status.setRollbackOnly();
		});

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents", Integer.class)).isZero();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isEqualTo(1);
		Files.delete(blocker.get());
		fileDeletionService.retryPending();
		assertThat(storedFile.get()).doesNotExist();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();
	}

	@Test
	void rejectsUnsupportedUploadWithoutCreatingMetadataOrFile() throws Exception {
		MockMultipartFile file = new MockMultipartFile(
				"file", "notes.txt", "text/plain", "not-a-document".getBytes());

		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("REQUEST_REJECTED"))
				.andExpect(jsonPath("$.path").value("/api/v1/courses/" + COURSE_ID + "/documents"));

		assertRejectedUploadLeftNoData();
	}

	@Test
	void ownerCanReprocessExistingDocument() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "reprocess.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
			docx("A component accepts dependencies through its constructor."));
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file).header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated()).andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
				"/api/v1/courses/{courseId}/documents/{documentId}/reprocess", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(documentId))
				.andExpect(jsonPath("$.processingStatus").value("READY"));
	}

	@Test
	void failedReprocessingDoesNotPreviewStaleChunks() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "stale.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("Dependency injection gives an object its dependencies."));
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file).header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.processingStatus").value("READY"))
				.andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_chunks WHERE document_id = ?", Integer.class, documentId))
				.isEqualTo(1);
		String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);
		Files.delete(STORAGE_ROOT.resolve(storagePath));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
				"/api/v1/courses/{courseId}/documents/{documentId}/reprocess", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.processingStatus").value("FAILED"));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_chunks WHERE document_id = ?", Integer.class, documentId))
				.isZero();

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents/{documentId}/preview", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.processingStatus").value("FAILED"))
				.andExpect(jsonPath("$.chunkCount").value(0))
				.andExpect(jsonPath("$.excerpts.length()").value(0));
	}

	@Test
	void failedLegacyDocumentDoesNotExposePreviouslyStoredPreview() throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", "legacy.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("Legacy text should not be shown after processing fails."));
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file).header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated()).andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		jdbc.update("UPDATE documents SET processing_status = 'FAILED' WHERE id = ?", documentId);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_chunks WHERE document_id = ?", Integer.class, documentId))
				.isEqualTo(1);

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents/{documentId}/preview", COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.processingStatus").value("FAILED"))
				.andExpect(jsonPath("$.chunkCount").value(0))
				.andExpect(jsonPath("$.excerpts.length()").value(0));
	}

	@Test
	void rejectsUploadWhenMultipartFileIsMissing() throws Exception {
		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
				.andExpect(jsonPath("$.path").value("/api/v1/courses/" + COURSE_ID + "/documents"));

		assertRejectedUploadLeftNoData();
	}

	@Test
	void rejectsUploadLargerThanTenMegabytes() throws Exception {
		MockMultipartFile oversizedFile = new MockMultipartFile(
				"file", "oversized.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1]);

		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(oversizedFile)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));

		assertRejectedUploadLeftNoData();
	}

	@Test
	void rejectsExcessivelyLongFileName() throws Exception {
		String longFileName = "a".repeat(252) + ".pdf";
		MockMultipartFile file = new MockMultipartFile(
				"file", longFileName, "application/pdf", "content".getBytes());

		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));

		assertRejectedUploadLeftNoData();
	}

	@Test
	void rejectsContentTypeThatDoesNotMatchSupportedDocument() throws Exception {
		MockMultipartFile spoofedFile = new MockMultipartFile(
				"file", "spoofed.pdf", "text/plain", "not-a-pdf".getBytes());

		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(spoofedFile)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));

		assertRejectedUploadLeftNoData();
	}

	@Test
	void otherUserCannotAccessDocumentsFromCourseTheyDoNotOwn() throws Exception {
		MockMultipartFile ownerFile = new MockMultipartFile(
				"file", "private.pdf", "application/pdf", "private-content".getBytes());
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(ownerFile)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated())
				.andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		String storagePath = jdbc.queryForObject(
				"SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.header("X-User-Id", OTHER_USER_ID))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
		mockMvc.perform(get("/api/v1/courses/{courseId}/documents/{documentId}", COURSE_ID, documentId)
				.header("X-User-Id", OTHER_USER_ID))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/v1/courses/{courseId}/documents/{documentId}", COURSE_ID, documentId)
				.header("X-User-Id", OTHER_USER_ID))
				.andExpect(status().isNotFound());
		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(new MockMultipartFile("file", "foreign.pdf", "application/pdf", "content".getBytes()))
				.header("X-User-Id", OTHER_USER_ID))
				.andExpect(status().isNotFound());

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents", Integer.class)).isEqualTo(1);
		assertThat(STORAGE_ROOT.resolve(storagePath)).exists();
	}

	@Test
	void uploadRequiresHeaderAndNonEmptyFileWithoutLeavingData() throws Exception {
		MockMultipartFile validFile = new MockMultipartFile(
				"file", "chapter-08.pdf", "application/pdf", "content".getBytes());

		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(validFile))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));
		assertRejectedUploadLeftNoData();

		MockMultipartFile emptyFile = new MockMultipartFile(
				"file", "empty.pdf", "application/pdf", new byte[0]);
		mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(emptyFile)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("REQUEST_REJECTED"));
		assertRejectedUploadLeftNoData();
	}

	@Test
	void documentCannotBeReadOrDeletedThroughAnotherOwnedCourse() throws Exception {
		jdbc.update("INSERT INTO courses (id, owner_id, name, code) VALUES (?, ?, ?, ?)",
				SECOND_COURSE_ID, OWNER_ID, "Second Course", "SEC101");
		MockMultipartFile file = new MockMultipartFile(
				"file", "scoped.pdf", "application/pdf", "course-scoped-content".getBytes());
		MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", COURSE_ID)
				.file(file)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isCreated())
				.andReturn();
		long documentId = ((Number) com.jayway.jsonpath.JsonPath.read(
				uploadResult.getResponse().getContentAsString(), "$.id")).longValue();
		String storagePath = jdbc.queryForObject(
				"SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);

		mockMvc.perform(get("/api/v1/courses/{courseId}/documents/{documentId}", SECOND_COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
		mockMvc.perform(delete("/api/v1/courses/{courseId}/documents/{documentId}", SECOND_COURSE_ID, documentId)
				.header("X-User-Id", OWNER_ID))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));

		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE id = ?", Integer.class, documentId))
				.isEqualTo(1);
		assertThat(STORAGE_ROOT.resolve(storagePath)).exists();
	}

	private void assertRejectedUploadLeftNoData() {
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents", Integer.class)).isZero();
		assertThat(Files.exists(STORAGE_ROOT)).isFalse();
	}

	private byte[] docx(String text) throws IOException {
		try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			document.createParagraph().createRun().setText(text);
			document.write(output);
			return output.toByteArray();
		}
	}

	private static void clearStorage() throws IOException {
		if (!Files.exists(STORAGE_ROOT)) return;
		try (var paths = Files.walk(STORAGE_ROOT)) {
			for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
				Files.deleteIfExists(path);
			}
		}
	}
}
