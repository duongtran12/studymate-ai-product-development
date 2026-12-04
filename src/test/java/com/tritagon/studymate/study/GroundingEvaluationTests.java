package com.tritagon.studymate.study;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tritagon.studymate.document.CourseDocument;
import com.tritagon.studymate.document.CourseDocumentRepository;
import com.tritagon.studymate.document.DocumentChunk;
import com.tritagon.studymate.document.DocumentChunkRepository;

@ExtendWith(MockitoExtension.class)
class GroundingEvaluationTests {

	private static final long COURSE_ID = 1L;
	private static final List<Long> DOCUMENT_IDS = List.of(11L, 12L, 13L);

	@Mock private CourseDocumentRepository documents;
	@Mock private DocumentChunkRepository chunks;

	@BeforeEach
	void setUp() {
		addDocument(11L, "kiem-thu.docx", "Kiểm thử đơn vị kiểm tra một hàm hoặc một lớp trong phạm vi cô lập. Mock được dùng để thay thế phụ thuộc bên ngoài.");
		addDocument(12L, "co-so-du-lieu.docx", "Trong cơ sở dữ liệu quan hệ, khóa chính định danh bản ghi. Khóa ngoại tham chiếu đến khóa chính của bảng khác. SQL JOIN kết hợp các bảng theo điều kiện liên kết.");
		addDocument(13L, "mang-may-tinh.docx", "IP chịu trách nhiệm địa chỉ và định tuyến gói tin. TCP hỗ trợ truyền dữ liệu đáng tin cậy và đúng thứ tự.");
	}

	@Test
	void selectedSourcesAnswerSupportedQuestionsAndRejectOutOfScopeQuestions() {
		LexicalGroundedAnswerGenerator generator = new LexicalGroundedAnswerGenerator(documents, chunks, Optional.empty());
		List<Case> cases = List.of(
				new Case("Kiểm thử đơn vị kiểm tra gì?", 11L),
				new Case("Mock thay thế phụ thuộc bên ngoài ra sao?", 11L),
				new Case("Phạm vi kiểm thử đơn vị là gì?", 11L),
				new Case("Khóa chính định danh gì?", 12L),
				new Case("Khóa ngoại tham chiếu đến đâu?", 12L),
				new Case("SQL JOIN kết hợp các bảng như thế nào?", 12L),
				new Case("IP định tuyến gói tin như thế nào?", 13L),
				new Case("TCP truyền dữ liệu đúng thứ tự không?", 13L),
				new Case("Kiểm thử trong y tế có quy trình nào?", null),
				new Case("Kiểm thử trong y tế dùng thuốc nào?", null),
				new Case("SQL injection gây lộ dữ liệu ra sao?", null),
				new Case("TCP congestion control xử lý tắc nghẽn thế nào?", null),
				new Case("Tài liệu có phương pháp học tiếng Anh không?", null));

		for (Case testCase : cases) {
			GroundedAnswer answer = generator.generate(new GroundedAnswerRequest(testCase.question(), COURSE_ID, DOCUMENT_IDS));
			if (testCase.expectedDocumentId() == null) {
				assertThat(answer.status()).as(testCase.question()).isEqualTo(GroundingStatus.INSUFFICIENT_CONTEXT);
				assertThat(answer.citations()).as(testCase.question()).isEmpty();
			} else {
				assertThat(answer.status()).as(testCase.question()).isEqualTo(GroundingStatus.SUPPORTED);
				assertThat(answer.citations().getFirst().documentId()).as(testCase.question())
						.isEqualTo(testCase.expectedDocumentId());
			}
		}
	}

	private void addDocument(long id, String name, String content) {
		OffsetDateTime now = OffsetDateTime.now();
		CourseDocument document = new CourseDocument(id, COURSE_ID, name, "demo/" + name,
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document", 100L, "READY", now, now);
		when(documents.findByIdAndCourseId(id, COURSE_ID)).thenReturn(Optional.of(document));
		when(chunks.findAllByDocumentIdOrderByChunkIndexAsc(id))
				.thenReturn(List.of(new DocumentChunk(id + 100, id, 0, content, now)));
	}

	private record Case(String question, Long expectedDocumentId) { }
}
