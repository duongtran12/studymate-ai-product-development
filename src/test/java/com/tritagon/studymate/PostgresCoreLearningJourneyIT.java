package com.tritagon.studymate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.tritagon.studymate.document.CourseDocumentResponse;
import com.tritagon.studymate.document.CourseDocumentService;
import com.tritagon.studymate.document.DocumentFileDeletionService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres-smoke")
class PostgresCoreLearningJourneyIT {
	@Autowired private MockMvc mockMvc;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private CourseDocumentService documentService;
	@Autowired private DocumentFileDeletionService fileDeletionService;
	@Autowired private PlatformTransactionManager transactionManager;

	@DynamicPropertySource
	static void storage(DynamicPropertyRegistry registry) {
		registry.add("studymate.storage.local-root", () -> Path.of("target", "postgres-journey-storage").toAbsolutePath().toString());
	}

	@Test
	void learnerJourneyPersistsOnPostgres() throws Exception {
		String token = text(mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"postgres-journey@example.test\",\"password\":\"safe-password\",\"displayName\":\"Postgres Learner\"}"))
			.andExpect(status().isCreated()).andReturn(), "$.token");
		String auth = "Bearer " + token;
		long courseId = id(mockMvc.perform(post("/api/v1/courses").header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Software Testing\",\"code\":\"SWT-PG\"}"))
			.andExpect(status().isCreated()).andReturn());
		MockMultipartFile file = new MockMultipartFile("file", "unit-testing.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("Unit testing checks one isolated part of an application."));
		long documentId = id(mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", courseId)
				.file(file).header("Authorization", auth))
			.andExpect(status().isCreated()).andExpect(jsonPath("$.processingStatus").value("READY")).andReturn());
		long sessionId = id(mockMvc.perform(post("/api/v1/study-sessions").header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"courseId\":%d,\"title\":\"Ôn unit test\",\"documentIds\":[%d]}".formatted(courseId, documentId)))
			.andExpect(status().isCreated()).andReturn());
		List<Long> responseTimesMs = new ArrayList<>();
		for (int sample = 0; sample < 20; sample++) {
			long started = System.nanoTime();
			mockMvc.perform(post("/api/v1/study-sessions/{sessionId}/messages", sessionId).header("Authorization", auth)
					.contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"Unit testing kiểm tra điều gì?\"}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.assistantMessage.groundingStatus").value("SUPPORTED"))
				.andExpect(jsonPath("$.assistantMessage.citations[0].documentId").value(documentId));
			responseTimesMs.add((System.nanoTime() - started) / 1_000_000);
		}
		responseTimesMs.sort(Long::compareTo);
		System.out.printf("POSTGRES_QA_LATENCY samples=20 p50_ms=%d p95_ms=%d max_ms=%d%n",
				responseTimesMs.get(9), responseTimesMs.get(18), responseTimesMs.get(19));
		mockMvc.perform(post("/api/v1/study-sessions/{sessionId}/messages", sessionId).header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"Kiểm thử trong y tế dùng thuốc nào?\"}"))
			.andExpect(status().isCreated()).andExpect(jsonPath("$.assistantMessage.groundingStatus").value("INSUFFICIENT_CONTEXT"))
			.andExpect(jsonPath("$.assistantMessage.citations.length()").value(0));
		MvcResult quiz = mockMvc.perform(post("/api/v1/courses/{courseId}/quizzes", courseId).header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content("""
					{"title":"Ôn unit testing","documentIds":[%d],"questions":[
					 {"questionType":"SHORT_ANSWER","questionText":"Unit testing kiểm tra phạm vi nào?","answerText":"one isolated part","explanation":"Một phần cô lập."}
					]}
					""".formatted(documentId)))
			.andExpect(status().isCreated()).andExpect(jsonPath("$.questions[0].questionType").value("SHORT_ANSWER"))
			.andReturn();
		long quizId = id(quiz);
		long questionId = number(quiz, "$.questions[0].id");
		mockMvc.perform(post("/api/v1/quizzes/{quizId}/attempts", quizId).header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"answers\":[{\"questionId\":%d,\"answerText\":\"one isolated part\"}]}".formatted(questionId)))
			.andExpect(status().isCreated()).andExpect(jsonPath("$.score").value(100.00));
		mockMvc.perform(get("/api/v1/quizzes/{quizId}/attempts", quizId).header("Authorization", auth))
			.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM quiz_attempts WHERE quiz_id = ?", Integer.class, quizId)).isEqualTo(1);
	}

	@Test
	void fileDeletionAndUploadRollbackStayConsistentOnPostgres() throws Exception {
		String email = "postgres-file-lifecycle@example.test";
		String token = text(mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"%s\",\"password\":\"safe-password\",\"displayName\":\"File Tester\"}".formatted(email)))
				.andExpect(status().isCreated()).andReturn(), "$.token");
		String auth = "Bearer " + token;
		long userId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
		long courseId = id(mockMvc.perform(post("/api/v1/courses").header("Authorization", auth)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"File lifecycle\"}"))
				.andExpect(status().isCreated()).andReturn());
		MockMultipartFile file = new MockMultipartFile("file", "lifecycle.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				docx("File lifecycle checks on PostgreSQL."));
		long documentId = id(mockMvc.perform(multipart("/api/v1/courses/{courseId}/documents", courseId)
				.file(file).header("Authorization", auth))
				.andExpect(status().isCreated()).andReturn());
		String storagePath = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?", String.class, documentId);
		Path storedFile = Path.of("target", "postgres-journey-storage").toAbsolutePath().resolve(storagePath);
		assertThat(storedFile).exists();
		Files.delete(storedFile);
		Files.createDirectory(storedFile);
		Path blocker = storedFile.resolve("blocker.txt");
		Files.writeString(blocker, "prevent immediate cleanup");

		mockMvc.perform(delete("/api/v1/courses/{courseId}/documents/{documentId}", courseId, documentId)
				.header("Authorization", auth)).andExpect(status().isNoContent());
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE id = ?", Integer.class, documentId)).isZero();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isEqualTo(1);
		Files.delete(blocker);
		fileDeletionService.retryPending();
		assertThat(storedFile).doesNotExist();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();

		AtomicReference<Path> rolledBackFile = new AtomicReference<>();
		new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
			CourseDocumentResponse uploaded = documentService.upload(userId, courseId, file);
			String path = jdbc.queryForObject("SELECT storage_path FROM documents WHERE id = ?", String.class, uploaded.id());
			rolledBackFile.set(Path.of("target", "postgres-journey-storage").toAbsolutePath().resolve(path));
			assertThat(rolledBackFile.get()).exists();
			transaction.setRollbackOnly();
		});
		assertThat(rolledBackFile.get()).doesNotExist();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM documents WHERE course_id = ?", Integer.class, courseId)).isZero();
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM document_file_deletions", Integer.class)).isZero();
	}

	private long id(MvcResult result) throws Exception { return number(result, "$.id"); }
	private long number(MvcResult result, String path) throws Exception {
		return ((Number) com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), path)).longValue();
	}
	private String text(MvcResult result, String path) throws Exception {
		return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), path);
	}
	private byte[] docx(String content) throws Exception {
		try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			document.createParagraph().createRun().setText(content);
			document.write(output);
			return output.toByteArray();
		}
	}
}
