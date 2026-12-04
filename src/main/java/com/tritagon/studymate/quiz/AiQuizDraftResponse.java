package com.tritagon.studymate.quiz;

import java.util.List;

public record AiQuizDraftResponse(String title, List<AiQuizQuestionDraft> questions, List<Long> documentIds) {
}
