import { useCallback, useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { getUserErrorMessage } from "../api/apiError";
import { getCourses } from "../api/courseApi";
import { getDocuments } from "../api/documentLibraryApi";
import { createQuiz, deleteQuiz, generateQuiz, getAiStatus, getCourseQuizzes, getQuizAttempts, submitQuizAttempt } from "../api/quizApi";
import { EmptyState, ErrorState, LoadingState } from "../components/ContentState";
import { useAsyncRequest } from "../hooks/useAsyncRequest";

function asPrototype(quiz) {
  if (quiz?.questions) return quiz;
  if (!quiz?.question || !Array.isArray(quiz.options) || quiz.options.length === 0) return null;
  return { ...quiz, questions: [{ id: "prototype-question", questionText: quiz.question, options: quiz.options, correctAnswer: quiz.correctAnswer }] };
}

function normalizedText(value) {
  return String(value ?? "").trim().replace(/\s+/g, " ").toLocaleLowerCase("vi-VN");
}

let nextManualQuestionId = 0;
function newManualQuestion() {
  return { clientId: ++nextManualQuestionId, questionType: "MULTIPLE_CHOICE", questionText: "", options: "", answerText: "", explanation: "" };
}

export default function QuizPage({ quiz, loading = false, error = "", onRetry }) {
  const suppliedQuiz = asPrototype(quiz);
  const [searchParams] = useSearchParams();
  const [courseId, setCourseId] = useState(() => searchParams.get("course") ?? "");
  const [quizId, setQuizId] = useState(() => searchParams.get("quiz") ?? "");
  const [quizSearch, setQuizSearch] = useState("");
  const [answers, setAnswers] = useState({});
  const [attempt, setAttempt] = useState(null);
  const [submitError, setSubmitError] = useState("");
  const [submitting, setSubmitting] = useState(false);
	const [deletingQuiz, setDeletingQuiz] = useState(false);
	const [generating, setGenerating] = useState(false);
	const [generationError, setGenerationError] = useState("");
	const [generationOptions, setGenerationOptions] = useState({ questionCount: 3, difficulty: "MEDIUM" });
	const [generatedDraft, setGeneratedDraft] = useState(null);
	const [aiStatus, setAiStatus] = useState(null);
  const [showCreator, setShowCreator] = useState(false);
  const [draft, setDraft] = useState(() => ({ title: "", questions: [newManualQuestion()] }));
  const [creatorError, setCreatorError] = useState("");
  const [sourceDocumentIds, setSourceDocumentIds] = useState([]);
  const { data: courses, loading: loadingCourses, error: coursesError, run: loadCourses, retry: retryCourses, cancel: cancelCourses } = useAsyncRequest(getCourses, { initialData: [], initialLoading: !suppliedQuiz });
  const requestQuizzes = useCallback((signal, selectedCourseId) => getCourseQuizzes(selectedCourseId, signal), []);
  const { data: quizzes, loading: loadingQuizzes, error: quizzesError, setData: setQuizzes, run: loadQuizzes, retry: retryQuizzes, cancel: cancelQuizzes } = useAsyncRequest(requestQuizzes, { initialData: [] });
  const requestDocuments = useCallback((signal, selectedCourseId) => getDocuments(selectedCourseId, signal), []);
  const { data: documents, loading: loadingDocuments, run: loadDocuments, cancel: cancelDocuments } = useAsyncRequest(requestDocuments, { initialData: [] });
  const requestAttempts = useCallback((signal, selectedQuizId) => getQuizAttempts(selectedQuizId, signal), []);
  const { data: attempts, loading: loadingAttempts, error: attemptsError, setData: setAttempts, run: loadAttempts, retry: retryAttempts, cancel: cancelAttempts } = useAsyncRequest(requestAttempts, { initialData: [] });

  useEffect(() => {
    if (suppliedQuiz) return undefined;
    loadCourses();
    return cancelCourses;
  }, [cancelCourses, loadCourses, suppliedQuiz]);

  useEffect(() => {
    if (suppliedQuiz) return;
    setCourseId((current) => current || (courses[0]?.id ? String(courses[0].id) : ""));
  }, [courses, suppliedQuiz]);

  useEffect(() => {
    if (suppliedQuiz) return undefined;
    if (!courseId) { setQuizzes([]); return undefined; }
    loadQuizzes(courseId);
    return cancelQuizzes;
  }, [cancelQuizzes, courseId, loadQuizzes, setQuizzes, suppliedQuiz]);

  useEffect(() => {
    if (suppliedQuiz) return undefined;
    if (!courseId) return undefined;
    loadDocuments(courseId);
    return cancelDocuments;
  }, [cancelDocuments, courseId, loadDocuments, suppliedQuiz]);

  useEffect(() => {
    if (suppliedQuiz) return;
    setQuizId((current) => quizzes.some((item) => String(item.id) === current) ? current : (quizzes[0]?.id ? String(quizzes[0].id) : ""));
  }, [quizzes, suppliedQuiz]);

  useEffect(() => {
    if (suppliedQuiz) return undefined;
    if (!quizId) { setAttempts([]); return undefined; }
    loadAttempts(quizId);
    return cancelAttempts;
  }, [cancelAttempts, loadAttempts, quizId, setAttempts, suppliedQuiz]);

  useEffect(() => {
    if (suppliedQuiz) return undefined;
    const controller = new AbortController();
    getAiStatus(controller.signal).then(setAiStatus).catch(() => setAiStatus({ ready: false, message: "Không thể kiểm tra trạng thái AI." }));
    return () => controller.abort();
  }, [suppliedQuiz]);

  const activeQuiz = suppliedQuiz ?? quizzes.find((item) => String(item.id) === quizId);
  const filteredQuizzes = quizzes.filter((item) => item.title.toLocaleLowerCase("vi-VN").includes(quizSearch.trim().toLocaleLowerCase("vi-VN")));
  const questions = activeQuiz?.questions ?? [];
  const selectedCourse = courses.find((course) => String(course.id) === courseId);
  const sourceDocuments = documents.filter((document) => activeQuiz?.documentIds?.includes(document.id));
  const busy = loading || (!suppliedQuiz && (loadingCourses || loadingQuizzes));
  const requestError = error || coursesError || quizzesError || submitError;

  function resetAttempt() { setAnswers({}); setAttempt(null); setSubmitError(""); }
  function chooseAnswer(questionId, option) { setAnswers((current) => ({ ...current, [questionId]: option })); setAttempt(null); }
  function selectCourse(value) {
    setCourseId(value);
    setSourceDocumentIds([]);
    setGeneratedDraft(null);
    setShowCreator(false);
    setCreatorError("");
    resetAttempt();
  }
  function updateDraft(field, value) { setDraft((current) => ({ ...current, [field]: value })); }
  function updateDraftQuestion(index, field, value) {
    setDraft((current) => ({ ...current, questions: current.questions.map((question, position) => position === index ? { ...question, [field]: value } : question) }));
  }
  function addDraftQuestion() { setDraft((current) => ({ ...current, questions: [...current.questions, newManualQuestion()] })); }
  function removeDraftQuestion(index) {
    setDraft((current) => ({ ...current, questions: current.questions.length > 1 ? current.questions.filter((_, position) => position !== index) : current.questions }));
  }
  async function createManualQuiz(event) {
    event.preventDefault();
    const preparedQuestions = draft.questions.map((question) => ({
      questionType: question.questionType,
      questionText: question.questionText.trim(),
      options: question.questionType === "SHORT_ANSWER" ? [] : question.options.split("\n").map((option) => option.trim()).filter(Boolean),
      answerText: question.answerText.trim(),
      explanation: question.explanation.trim(),
    }));
    const invalidIndex = preparedQuestions.findIndex((question) => !question.questionText || !question.answerText
      || question.questionType === "MULTIPLE_CHOICE" && (question.options.length < 2 || !question.options.includes(question.answerText)));
    if (invalidIndex !== -1) {
      setCreatorError(`Câu ${invalidIndex + 1}: nhập câu hỏi, đáp án đúng và ít nhất hai lựa chọn nếu là trắc nghiệm.`);
      return;
    }
    setSubmitting(true);
    setCreatorError("");
    try {
      const created = await createQuiz(courseId, { title: draft.title.trim(), questions: preparedQuestions, documentIds: sourceDocumentIds });
      setQuizzes((current) => [created, ...current]);
      setQuizId(String(created.id));
      setDraft({ title: "", questions: [newManualQuestion()] });
      setSourceDocumentIds([]);
      setShowCreator(false);
    } catch (requestFailure) { setCreatorError(getUserErrorMessage(requestFailure)); }
    finally { setSubmitting(false); }
  }
  async function createAiQuiz() {
    if (sourceDocumentIds.length === 0) { setGenerationError("Chọn ít nhất một tài liệu sẵn sàng trước."); return; }
    setGenerating(true); setGenerationError("");
    try {
      const draft = await generateQuiz(courseId, { documentIds: sourceDocumentIds, ...generationOptions });
      setGeneratedDraft(draft);
    } catch (requestFailure) { setGenerationError(getUserErrorMessage(requestFailure)); }
    finally { setGenerating(false); }
  }
  async function saveGeneratedDraft() {
    if (!generatedDraft || submitting) return;
    if (generatedDraft.questions.some((question) => !normalizedText(question.answerText)
      || !normalizedText(question.sourceQuote).includes(normalizedText(question.answerText))
      || !question.options.some((option) => normalizedText(option) === normalizedText(question.answerText)))) {
      setGenerationError("Đáp án đã sửa không còn khớp với đoạn trích hoặc các lựa chọn. Hãy kiểm tra lại trước khi lưu.");
      return;
    }
    setSubmitting(true); setGenerationError("");
    try {
      const reviewedQuiz = { ...generatedDraft, questions: generatedDraft.questions.map(({ sourceQuote, sourceDocumentId, ...question }) => ({
        ...question,
        explanation: [question.explanation?.trim(), `Trích tài liệu #${sourceDocumentId}: “${sourceQuote}”`].filter(Boolean).join("\n\n"),
      })) };
      const created = await createQuiz(courseId, reviewedQuiz);
      setQuizzes((current) => [created, ...current]); setQuizId(String(created.id)); setGeneratedDraft(null); setSourceDocumentIds([]);
    } catch (requestFailure) { setGenerationError(getUserErrorMessage(requestFailure)); }
    finally { setSubmitting(false); }
  }
  function updateGeneratedQuestion(index, field, value) {
    setGeneratedDraft((current) => ({ ...current, questions: current.questions.map((question, questionIndex) => questionIndex === index ? { ...question, [field]: value } : question) }));
  }
  function updateGeneratedOption(questionIndex, optionIndex, value) {
    setGeneratedDraft((current) => ({ ...current, questions: current.questions.map((question, index) => index === questionIndex ? { ...question, options: question.options.map((option, itemIndex) => itemIndex === optionIndex ? value : option) } : question) }));
  }
  async function submit() {
    if (questions.some((question) => !answers[question.id]?.trim())) return;
    setSubmitError("");
    if (suppliedQuiz) {
      const correctCount = questions.filter((question) => answers[question.id] === question.correctAnswer).length;
      setAttempt({ correctCount, questionCount: questions.length, score: Math.round(correctCount * 100 / questions.length), local: true, feedback: questions.map((question) => ({ questionId: question.id, selectedAnswer: answers[question.id], correctAnswer: question.correctAnswer, correct: answers[question.id] === question.correctAnswer, explanation: question.explanation })) });
      return;
    }
    setSubmitting(true);
    try {
      const result = await submitQuizAttempt(activeQuiz.id, questions.map((question) => ({ questionId: question.id, answerText: answers[question.id] })));
      setAttempt(result);
      await loadAttempts(activeQuiz.id);
    } catch (requestFailure) { setSubmitError(getUserErrorMessage(requestFailure)); }
    finally { setSubmitting(false); }
  }
  async function removeQuiz() {
    if (!activeQuiz || !window.confirm(`Xóa bộ quiz “${activeQuiz.title}” và lịch sử làm bài?`)) return;
    setDeletingQuiz(true);
    setSubmitError("");
    try {
      await deleteQuiz(activeQuiz.id);
      setQuizzes((current) => current.filter((item) => item.id !== activeQuiz.id));
      setQuizId("");
      resetAttempt();
    } catch (requestFailure) { setSubmitError(getUserErrorMessage(requestFailure)); }
    finally { setDeletingQuiz(false); }
  }

  if (requestError) return <section className="page-section"><ErrorState message={requestError} onRetry={error || coursesError ? (onRetry ?? retryCourses) : retryQuizzes} /></section>;
  if (quiz && !suppliedQuiz) return <section className="page-section"><p className="eyebrow">Ôn tập từ tài liệu</p><h1>Quiz môn học</h1><EmptyState title="Chưa có quiz" description="Dữ liệu bộ câu hỏi không hợp lệ hoặc chưa có lựa chọn để làm bài." /></section>;
  if (busy) return <section className="page-section"><LoadingState message="Đang chuẩn bị quiz…" /></section>;
  if (!suppliedQuiz && courses.length === 0) return <section className="page-section"><EmptyState title="Chưa có môn học" description="Hãy tạo một môn học trước khi làm quiz." /></section>;
  const toggleSourceDocument = (documentId) => setSourceDocumentIds((current) => current.includes(documentId)
    ? current.filter((id) => id !== documentId) : [...current, documentId]);
  const creationTools = !suppliedQuiz && <div className="quiz-creation-tools">
    {generatedDraft ? <AiQuizPreview draft={generatedDraft} busy={submitting} error={generationError} onCancel={() => setGeneratedDraft(null)} onOptionChange={updateGeneratedOption} onQuestionChange={updateGeneratedQuestion} onSave={saveGeneratedDraft} /> : <>
      <button className="primary-button" type="button" onClick={() => { setShowCreator((current) => !current); setCreatorError(""); }}>{showCreator ? "Đóng biểu mẫu" : "Tạo quiz thủ công"}</button>
      {showCreator && <QuizCreator draft={draft} disabled={submitting} error={creatorError} documents={documents} documentsLoading={loadingDocuments} selectedDocumentIds={sourceDocumentIds} onDocumentToggle={toggleSourceDocument} onChange={updateDraft} onQuestionChange={updateDraftQuestion} onAddQuestion={addDraftQuestion} onRemoveQuestion={removeDraftQuestion} onSubmit={createManualQuiz} />}
      {!showCreator && <AiQuizGenerator aiStatus={aiStatus} documents={documents} documentsLoading={loadingDocuments} error={generationError} generating={generating} options={generationOptions} selectedDocumentIds={sourceDocumentIds} onGenerate={createAiQuiz} onOptionsChange={(field, value) => setGenerationOptions((current) => ({ ...current, [field]: field === "questionCount" ? Number(value) : value }))} onDocumentToggle={toggleSourceDocument} />}
    </>}
  </div>;
  if (!activeQuiz || questions.length === 0) return <section className="page-section"><p className="eyebrow">Ôn tập từ tài liệu</p><h1>Quiz môn học</h1>{!suppliedQuiz && <CoursePicker courses={courses} value={courseId} onChange={selectCourse} />}<EmptyState title="Chưa có quiz" description="Tạo bộ câu hỏi cho môn học này để bắt đầu ôn tập." />{creationTools}</section>;

  const complete = questions.every((question) => answers[question.id]?.trim());
  return <section className="page-section" aria-labelledby="quiz-title">
    <p className="eyebrow">{selectedCourse?.name ?? "Ôn tập từ tài liệu"}</p>
    <h1 id="quiz-title">{activeQuiz.title}</h1>
    <p className="page-intro">Chọn đáp án hoặc viết câu trả lời, sau đó nộp bài để xem kết quả.</p>
    {!suppliedQuiz && <>
      <CoursePicker courses={courses} value={courseId} onChange={selectCourse} />
      {quizzes.length > 1 && <><label className="quiz-search"><span>Tìm bộ Quiz</span><input value={quizSearch} onChange={(event) => setQuizSearch(event.target.value)} placeholder="Nhập tiêu đề Quiz" /></label>{filteredQuizzes.length === 0 ? <p className="activity-message">Không tìm thấy bộ Quiz phù hợp.</p> : <label className="course-filter"><span>Chọn bộ quiz</span><select value={quizId} onChange={(event) => { setQuizId(event.target.value); resetAttempt(); }}>{filteredQuizzes.map((item) => <option key={item.id} value={item.id}>{item.title}</option>)}</select></label>}</>}
    </>}
    {creationTools}
    <div className="quiz-context"><strong>{suppliedQuiz ? "Nguồn đã chọn:" : "Bộ câu hỏi:"}</strong> {activeQuiz.source ?? `${questions.length} câu hỏi`}{!suppliedQuiz && activeQuiz.documentIds?.length > 0 && ` · ${activeQuiz.documentIds.length} tài liệu nguồn`}</div>
    {!suppliedQuiz && sourceDocuments.length > 0 && <ul className="quiz-source-list" aria-label="Tài liệu nguồn của Quiz">{sourceDocuments.map((document) => <li key={document.id}>⌁ {document.fileName}</li>)}</ul>}
    <article className="quiz-card">
      {questions.map((question, index) => {
        const feedback = attempt?.feedback?.find((item) => item.questionId === question.id);
        return <div className="quiz-question" key={question.id}>
        <p className="question-number">Câu {index + 1} / {questions.length}</p><h2>{question.questionText}</h2>
        {question.questionType === "SHORT_ANSWER" ? <label className="short-answer-field">Câu trả lời ngắn<textarea rows="3" value={answers[question.id] ?? ""} disabled={Boolean(attempt)} onChange={(event) => chooseAnswer(question.id, event.target.value)} placeholder="Viết câu trả lời của bạn" /></label> : <div className="answer-options">{question.options.map((option) => <label className={`answer-option ${feedback?.correctAnswer === option ? "answer-correct" : ""} ${feedback && !feedback.correct && feedback.selectedAnswer === option ? "answer-incorrect" : ""}`} key={option}><input type="radio" name={`quiz-answer-${question.id}`} disabled={Boolean(attempt)} checked={answers[question.id] === option} onChange={() => chooseAnswer(question.id, option)} />{option}</label>)}</div>}
        {feedback && <div className={`question-feedback ${feedback.correct ? "feedback-correct" : "feedback-incorrect"}`}><strong>{feedback.correct ? "Đúng rồi" : "Chưa chính xác"}</strong>{!feedback.correct && <span>Đáp án đúng: {feedback.correctAnswer}</span>}{feedback.explanation && <p>{feedback.explanation}</p>}</div>}
      </div>})}
      {attempt && <div className="quiz-feedback"><strong>{attempt.correctCount === attempt.questionCount ? "Chính xác." : "Đã nộp bài."}</strong><p>Bạn đúng {attempt.correctCount}/{attempt.questionCount} câu, đạt {attempt.score}%.</p>{suppliedQuiz?.source && <span>Nguồn: {suppliedQuiz.source}</span>}</div>}
      <div className="quiz-actions"><button className="text-button danger" disabled={submitting || deletingQuiz} onClick={removeQuiz} type="button">{deletingQuiz ? "Đang xóa…" : "Xóa quiz"}</button><button className="secondary-button" disabled={submitting || deletingQuiz} onClick={resetAttempt} type="button">Làm lại</button><button className="primary-button" disabled={!complete || Boolean(attempt) || submitting || deletingQuiz} onClick={submit} type="button">{submitting ? "Đang nộp…" : "Nộp câu trả lời"}</button></div>
    </article>
    {!suppliedQuiz && <QuizHistory attempts={attempts} loading={loadingAttempts} error={attemptsError} onRetry={retryAttempts} />}
  </section>;
}

function CoursePicker({ courses, value, onChange }) {
  return <label className="course-filter"><span>Chọn môn học</span><select value={value} onChange={(event) => onChange(event.target.value)}>{courses.map((course) => <option key={course.id} value={course.id}>{course.name}</option>)}</select></label>;
}

function QuizCreator({ draft, disabled, error, documents, documentsLoading, selectedDocumentIds, onDocumentToggle, onChange, onQuestionChange, onAddQuestion, onRemoveQuestion, onSubmit }) {
  return <form className="course-create-form course-editor" onSubmit={onSubmit}>
    <h2>Tạo quiz thủ công</h2>
    {error && <p className="form-error" role="alert">{error}</p>}
    <label>Tên bộ quiz<input required value={draft.title} onChange={(event) => onChange("title", event.target.value)} placeholder="Ví dụ: Ôn tập chương 1" /></label>
    {draft.questions.map((question, index) => <fieldset className="quiz-editor-question" key={question.clientId}>
      <legend>Câu {index + 1}</legend>
      {draft.questions.length > 1 && <button className="text-button danger quiz-remove-question" type="button" disabled={disabled} onClick={() => onRemoveQuestion(index)}>Xóa câu {index + 1}</button>}
      <label>Loại câu hỏi<select value={question.questionType} onChange={(event) => onQuestionChange(index, "questionType", event.target.value)}><option value="MULTIPLE_CHOICE">Trắc nghiệm</option><option value="SHORT_ANSWER">Trả lời ngắn</option></select></label>
      <label>Câu hỏi<input required value={question.questionText} onChange={(event) => onQuestionChange(index, "questionText", event.target.value)} placeholder="Nhập câu hỏi" /></label>
      {question.questionType === "MULTIPLE_CHOICE" && <label>Các lựa chọn (mỗi dòng một lựa chọn)<textarea required value={question.options} onChange={(event) => onQuestionChange(index, "options", event.target.value)} placeholder={"Lựa chọn A\nLựa chọn B"} rows="4" /></label>}
      <label>Đáp án đúng<input required value={question.answerText} onChange={(event) => onQuestionChange(index, "answerText", event.target.value)} placeholder={question.questionType === "SHORT_ANSWER" ? "Câu trả lời mẫu để so sánh chính xác" : "Phải trùng với một lựa chọn ở trên"} /></label>
      {question.questionType === "SHORT_ANSWER" && <p className="form-hint">Hệ thống so sánh văn bản sau khi bỏ khoảng trắng hai đầu và không phân biệt chữ hoa, chữ thường. Hãy viết đáp án mẫu ngắn, rõ ràng.</p>}
      <label>Giải thích (không bắt buộc)<textarea value={question.explanation} onChange={(event) => onQuestionChange(index, "explanation", event.target.value)} rows="3" /></label>
    </fieldset>)}
    <button className="secondary-button quiz-add-question" type="button" disabled={disabled} onClick={onAddQuestion}>+ Thêm câu hỏi</button>
    <fieldset className="quiz-source-picker"><legend>Tài liệu nguồn (không bắt buộc)</legend>{documentsLoading && <span>Đang tải tài liệu…</span>}{!documentsLoading && documents.length === 0 && <span>Môn học này chưa có tài liệu.</span>}{documents.map((document) => <label className={document.processingStatus !== "READY" ? "source-document-unavailable" : ""} key={document.id}><input type="checkbox" checked={selectedDocumentIds.includes(document.id)} disabled={document.processingStatus !== "READY"} onChange={() => onDocumentToggle(document.id)} />{document.fileName}{document.processingStatus !== "READY" && <small> · Chưa sẵn sàng</small>}</label>)}</fieldset>
    <button className="primary-button" disabled={disabled} type="submit">{disabled ? "Đang tạo…" : "Tạo quiz"}</button>
  </form>;
}

function AiQuizGenerator({ aiStatus, documents, documentsLoading, options, selectedDocumentIds, onDocumentToggle, onGenerate, onOptionsChange, generating, error }) {
  const readyDocuments = documents.filter((document) => document.processingStatus === "READY");
  return <section className="quiz-context"><strong>Tạo quiz bằng AI</strong><p>Chọn tài liệu đã sẵn sàng, số câu và mức độ khó trước khi tạo.</p>{aiStatus && <p className={aiStatus.ready ? "ai-ready" : "ai-unavailable"}>{aiStatus.message}</p>}{error && <p className="form-error">{error}</p>}<div className="ai-quiz-options"><label>Số câu<select value={options.questionCount} onChange={(event) => onOptionsChange("questionCount", event.target.value)}>{[1, 2, 3, 4, 5].map((count) => <option key={count} value={count}>{count} câu</option>)}</select></label><label>Mức độ<select value={options.difficulty} onChange={(event) => onOptionsChange("difficulty", event.target.value)}><option value="EASY">Dễ</option><option value="MEDIUM">Trung bình</option><option value="HARD">Khó</option></select></label></div>{documentsLoading ? <span>Đang tải tài liệu…</span> : readyDocuments.length === 0 ? <span>Chưa có tài liệu sẵn sàng.</span> : <fieldset className="quiz-source-picker"><legend>Nguồn cho AI</legend>{readyDocuments.map((document) => <label key={document.id}><input type="checkbox" checked={selectedDocumentIds.includes(document.id)} onChange={() => onDocumentToggle(document.id)} />{document.fileName}</label>)}</fieldset>}<button className="primary-button" type="button" disabled={generating || !aiStatus?.ready || selectedDocumentIds.length === 0} onClick={onGenerate}>{generating ? "AI đang tạo…" : "Tạo quiz từ tài liệu"}</button></section>;
}

function AiQuizPreview({ draft, busy, error, onCancel, onOptionChange, onQuestionChange, onSave }) {
  return <section className="ai-quiz-preview"><p className="eyebrow">Bản nháp AI</p><h2>Xem và chỉnh sửa trước khi lưu</h2><p>Đối chiếu từng câu hỏi và đáp án với đoạn trích. Đoạn trích được giữ trong phần giải thích khi lưu.</p>{error && <p className="form-error">{error}</p>}{draft.questions.map((question, questionIndex) => <article key={questionIndex}><label>Câu {questionIndex + 1}<textarea value={question.questionText} onChange={(event) => onQuestionChange(questionIndex, "questionText", event.target.value)} rows="2" /></label>{question.options.map((option, optionIndex) => <label key={optionIndex}>Lựa chọn {optionIndex + 1}<input value={option} onChange={(event) => onOptionChange(questionIndex, optionIndex, event.target.value)} /></label>)}<label>Đáp án đúng<input value={question.answerText} onChange={(event) => onQuestionChange(questionIndex, "answerText", event.target.value)} /></label><blockquote className="ai-source-quote">Tài liệu #{question.sourceDocumentId}: “{question.sourceQuote}”</blockquote><label>Giải thích<textarea value={question.explanation ?? ""} onChange={(event) => onQuestionChange(questionIndex, "explanation", event.target.value)} rows="2" /></label></article>)}<div className="quiz-actions"><button className="secondary-button" type="button" disabled={busy} onClick={onCancel}>Hủy bản nháp</button><button className="primary-button" type="button" disabled={busy} onClick={onSave}>{busy ? "Đang lưu…" : "Lưu Quiz"}</button></div></section>;
}

function QuizHistory({ attempts, loading, error, onRetry }) {
  return <section className="quiz-history" aria-live="polite">
    <h2>Lịch sử làm bài</h2>
    {loading && <p>Đang tải lịch sử…</p>}
    {!loading && error && <p className="form-error">{error} <button className="secondary-button" type="button" onClick={onRetry}>Thử lại</button></p>}
    {!loading && !error && attempts.length === 0 && <p>Chưa có lần làm bài nào.</p>}
    {!loading && !error && attempts.length > 0 && <ol>{attempts.map((item) => <li key={item.id}><strong>{item.score}%</strong> · {item.status === "SUBMITTED" ? "Đã nộp" : item.status} · {new Date(item.submittedAt).toLocaleString("vi-VN")}</li>)}</ol>}
  </section>;
}
