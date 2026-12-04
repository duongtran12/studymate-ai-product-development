package com.tritagon.studymate.quiz;

import java.util.List;

public record AiQuizQuestionDraft(String questionText, List<String> options, String answerText, String explanation,
		Long sourceDocumentId, String sourceQuote) {
}
