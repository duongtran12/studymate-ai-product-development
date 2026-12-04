package com.tritagon.studymate.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.tritagon.studymate.course.CourseAccessService;
import com.tritagon.studymate.document.CourseDocument;
import com.tritagon.studymate.document.CourseDocumentRepository;
import com.tritagon.studymate.document.DocumentChunk;
import com.tritagon.studymate.document.DocumentChunkRepository;
import com.tritagon.studymate.study.OpenAiCompatibleGroundedAnswerRewriter;

import tools.jackson.databind.ObjectMapper;

class AiQuizGenerationServiceTests {
	private static final String SOURCE = "Unit testing checks an isolated part of an application before integration testing.";
	private final CourseAccessService access = mock(CourseAccessService.class);
	private final CourseDocumentRepository documents = mock(CourseDocumentRepository.class);
	private final DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);
	private final OpenAiCompatibleGroundedAnswerRewriter provider = mock(OpenAiCompatibleGroundedAnswerRewriter.class);
	private final AiQuizGenerationService service = new AiQuizGenerationService(access, documents, chunks, Optional.of(provider), new ObjectMapper());

	@Test
	void acceptsAnswerOnlyWithVerbatimQuoteFromSelectedDocument() {
		setupDocument();
		when(provider.complete(anyString(), anyString())).thenReturn(Optional.of(response(SOURCE, "Unit testing")));
		AiQuizDraftResponse draft = service.generate(1L, 2L, new QuizGenerateRequest(List.of(3L), 1, "EASY"));
		assertThat(draft.questions().getFirst().sourceDocumentId()).isEqualTo(3L);
		assertThat(draft.questions().getFirst().sourceQuote()).isEqualTo(SOURCE);
	}

	@Test
	void rejectsInventedQuoteAndAnswerAbsentFromQuote() {
		setupDocument();
		for (String generated : List.of(
				response("Unit testing cures every disease.", "Unit testing"),
				response(SOURCE, "A clinical trial"),
				response("Unit testing checks an isolated part of an application before integration testing.", "A clinical trial"))) {
			when(provider.complete(anyString(), anyString())).thenReturn(Optional.of(generated));
			assertThatThrownBy(() -> service.generate(1L, 2L, new QuizGenerateRequest(List.of(3L), 1, "EASY")))
					.isInstanceOf(ResponseStatusException.class)
					.satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
		}
	}

	private void setupDocument() {
		when(documents.findByIdAndCourseId(3L, 2L)).thenReturn(Optional.of(new CourseDocument(3L, 2L, "notes.pdf", "notes.pdf", "application/pdf", 100L, "READY", null, null)));
		when(chunks.findTop3ByDocumentIdOrderByChunkIndexAsc(3L)).thenReturn(List.of(new DocumentChunk(4L, 3L, 0, SOURCE, null)));
	}

	private String response(String quote, String answer) {
		return "[{\"questionText\":\"What test?\",\"options\":[\"" + answer + "\",\"Unit\",\"Integration\",\"System\"],"
				+ "\"answerText\":\"" + answer + "\",\"explanation\":\"From notes\",\"sourceDocumentId\":3,\"sourceQuote\":\"" + quote + "\"}]";
	}
}
