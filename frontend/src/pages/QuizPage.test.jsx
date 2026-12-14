import { act, cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import QuizPage from "./QuizPage";

import { getCourses } from "../api/courseApi";
import { getDocuments } from "../api/documentLibraryApi";
import { createQuiz, generateQuiz, getAiStatus, getCourseQuizzes, getQuizAttempts, submitQuizAttempt } from "../api/quizApi";

vi.mock("../api/courseApi", () => ({ getCourses: vi.fn() }));
vi.mock("../api/documentLibraryApi", () => ({ getDocuments: vi.fn() }));
vi.mock("../api/quizApi", () => ({
  createQuiz: vi.fn(), deleteQuiz: vi.fn(), generateQuiz: vi.fn(), getAiStatus: vi.fn(), getCourseQuizzes: vi.fn(), getQuizAttempts: vi.fn(), submitQuizAttempt: vi.fn(),
}));

beforeEach(() => {
  vi.resetAllMocks();
  getCourses.mockResolvedValue([{ id: 7, name: "Software Testing" }]);
  getDocuments.mockResolvedValue([]);
  getCourseQuizzes.mockResolvedValue([]);
  getQuizAttempts.mockResolvedValue([]);
  getAiStatus.mockResolvedValue({ ready: false, message: "AI chưa sẵn sàng" });
});

function renderQuiz(page) {
  return render(<MemoryRouter>{page}</MemoryRouter>);
}

afterEach(() => {
  cleanup();
});

const validQuiz = {
  title: "Quiz: Software Architecture",
  source: "architecture.pdf",
  question: "Dependency injection cung cấp dependency từ đâu?",
  options: ["Bên ngoài", "Database", "CSS"],
  correctAnswer: "Bên ngoài",
};

describe("QuizPage regression states", () => {
  it("shows a loading state while a quiz is being prepared", () => {
    renderQuiz(<QuizPage loading />);

    expect(screen.getByRole("status").textContent).toContain("Đang chuẩn bị quiz");
  });

  it("shows an API error and allows retry", () => {
    const retry = vi.fn();
    renderQuiz(<QuizPage error="Không tải được quiz." onRetry={retry} />);

    expect(screen.getByRole("alert").textContent).toContain("Không tải được quiz.");
    fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
    expect(retry).toHaveBeenCalledOnce();
  });

  it("shows the empty state for invalid quiz input", () => {
    renderQuiz(<QuizPage quiz={{ ...validQuiz, options: [] }} />);

    expect(screen.getByText("Chưa có quiz")).toBeTruthy();
    expect(screen.queryByRole("radio")).toBeNull();
  });

  it("submits a valid answer with feedback and resets the attempt", () => {
    renderQuiz(<QuizPage quiz={validQuiz} />);
    const submit = screen.getByRole("button", { name: "Nộp câu trả lời" });

    expect(submit.disabled).toBe(true);
    fireEvent.click(screen.getByRole("radio", { name: "Bên ngoài" }));
    expect(submit.disabled).toBe(false);

    fireEvent.click(submit);
    expect(screen.getByText("Chính xác.")).toBeTruthy();
    expect(screen.getByText(/Nguồn: architecture\.pdf/)).toBeTruthy();
    expect(submit.disabled).toBe(true);

    act(() => {
      fireEvent.click(screen.getByRole("button", { name: "Làm lại" }));
    });
    expect(screen.queryByText("Chính xác.")).toBeNull();
    expect(screen.getByRole("button", { name: "Nộp câu trả lời" }).disabled).toBe(true);
  });

  it("filters the available quiz selector by title", async () => {
    getCourseQuizzes.mockResolvedValue([
      { id: 11, title: "Kiểm thử đơn vị", questions: [{ id: 1, questionText: "Câu 1", options: ["A", "B"], correctAnswer: "A" }] },
      { id: 12, title: "Kiểm thử tích hợp", questions: [{ id: 2, questionText: "Câu 2", options: ["A", "B"], correctAnswer: "B" }] },
    ]);
    render(<MemoryRouter initialEntries={["/quizzes?course=7&quiz=11"]}><QuizPage /></MemoryRouter>);

    await screen.findByRole("heading", { name: "Kiểm thử đơn vị" });
    fireEvent.change(screen.getByLabelText("Tìm bộ Quiz"), { target: { value: "tích hợp" } });
    await waitFor(() => expect(screen.getByRole("option", { name: "Kiểm thử tích hợp" })).toBeTruthy());
    expect(screen.queryByRole("option", { name: "Kiểm thử đơn vị" })).toBeNull();
  });

  it("lets a learner write and submit a short answer", async () => {
    getCourseQuizzes.mockResolvedValue([{ id: 11, title: "Ôn tập", questions: [{ id: 1, questionType: "SHORT_ANSWER", questionText: "Khái niệm?", options: [] }] }]);
    submitQuizAttempt.mockResolvedValue({ correctCount: 1, questionCount: 1, score: 100, feedback: [{ questionId: 1, correct: true, correctAnswer: "Một khái niệm" }] });
    render(<MemoryRouter initialEntries={["/quizzes?course=7&quiz=11"]}><QuizPage /></MemoryRouter>);
    const answer = await screen.findByLabelText("Câu trả lời ngắn");
    const submit = screen.getByRole("button", { name: "Nộp câu trả lời" });
    expect(submit.disabled).toBe(true);
    fireEvent.change(answer, { target: { value: "  " } });
    expect(submit.disabled).toBe(true);
    fireEvent.change(answer, { target: { value: "Một khái niệm" } });
    fireEvent.click(submit);
    await waitFor(() => expect(submitQuizAttempt).toHaveBeenCalledWith(11, [{ questionId: 1, answerText: "Một khái niệm" }]));
    expect(await screen.findByText("Đúng rồi")).toBeTruthy();
  });

  it("creates a multi-question manual quiz even when the course already has one", async () => {
    getCourseQuizzes.mockResolvedValue([{ id: 11, title: "Quiz cũ", questions: [{ id: 1, questionType: "MULTIPLE_CHOICE", questionText: "Câu cũ?", options: ["A", "B"], answerText: "A" }] }]);
    createQuiz.mockResolvedValue({ id: 12, title: "Ôn tập hai câu", questions: [
      { id: 2, questionType: "MULTIPLE_CHOICE", questionText: "Unit Test là gì?", options: ["Kiểm thử đơn vị", "Kiểm thử hệ thống"] },
      { id: 3, questionType: "SHORT_ANSWER", questionText: "Ba bước kiểm thử?", options: [] },
    ] });
    renderQuiz(<QuizPage />);
    await screen.findByRole("heading", { name: "Quiz cũ" });
    fireEvent.click(screen.getByRole("button", { name: "Tạo quiz thủ công" }));
    fireEvent.change(screen.getByLabelText("Tên bộ quiz"), { target: { value: "Ôn tập hai câu" } });
    const first = within(screen.getByRole("group", { name: "Câu 1" }));
    fireEvent.change(first.getByLabelText("Câu hỏi"), { target: { value: "Unit Test là gì?" } });
    fireEvent.change(first.getByLabelText("Các lựa chọn (mỗi dòng một lựa chọn)"), { target: { value: "Kiểm thử đơn vị\nKiểm thử hệ thống" } });
    fireEvent.change(first.getByLabelText("Đáp án đúng"), { target: { value: "Kiểm thử đơn vị" } });
    fireEvent.click(screen.getByRole("button", { name: "+ Thêm câu hỏi" }));
    fireEvent.click(screen.getByRole("button", { name: "Xóa câu 2" }));
    expect(screen.queryByRole("group", { name: "Câu 2" })).toBeNull();
    fireEvent.click(screen.getByRole("button", { name: "+ Thêm câu hỏi" }));
    const second = within(screen.getByRole("group", { name: "Câu 2" }));
    fireEvent.change(second.getByLabelText("Loại câu hỏi"), { target: { value: "SHORT_ANSWER" } });
    fireEvent.change(second.getByLabelText("Câu hỏi"), { target: { value: "Ba bước kiểm thử?" } });
    fireEvent.change(second.getByLabelText("Đáp án đúng"), { target: { value: "Arrange Act Assert" } });
    fireEvent.click(screen.getByRole("button", { name: "Tạo quiz", exact: true }));
    await waitFor(() => expect(createQuiz).toHaveBeenCalledOnce());
    expect(createQuiz).toHaveBeenCalledWith("7", { title: "Ôn tập hai câu", documentIds: [], questions: [
      { questionType: "MULTIPLE_CHOICE", questionText: "Unit Test là gì?", options: ["Kiểm thử đơn vị", "Kiểm thử hệ thống"], answerText: "Kiểm thử đơn vị", explanation: "" },
      { questionType: "SHORT_ANSWER", questionText: "Ba bước kiểm thử?", options: [], answerText: "Arrange Act Assert", explanation: "" },
    ] });
    expect(await screen.findByRole("heading", { name: "Ôn tập hai câu" })).toBeTruthy();
  });

  it("shows the AI source quote before saving and retains it in the explanation", async () => {
    getDocuments.mockResolvedValue([{ id: 8, fileName: "notes.pdf", processingStatus: "READY" }]);
    getAiStatus.mockResolvedValue({ ready: true, message: "AI sẵn sàng" });
    generateQuiz.mockResolvedValue({ title: "Ôn tập tự động", documentIds: [8], questions: [{ questionText: "Kiểm thử gì?", options: ["Unit test", "Integration", "System", "UI"], answerText: "Unit test", explanation: "Giải thích", sourceDocumentId: 8, sourceQuote: "Unit test kiểm tra một thành phần riêng lẻ." }] });
    createQuiz.mockResolvedValue({ id: 15, title: "Ôn tập tự động", questions: [{ id: 30, questionText: "Kiểm thử gì?", options: ["Unit test", "Integration", "System", "UI"] }] });
    renderQuiz(<QuizPage />);
    fireEvent.click(await screen.findByRole("checkbox", { name: "notes.pdf" }));
    fireEvent.click(screen.getByRole("button", { name: "Tạo quiz từ tài liệu" }));
    expect(await screen.findByText(/Unit test kiểm tra một thành phần riêng lẻ/)).toBeTruthy();
    fireEvent.click(screen.getByRole("button", { name: "Lưu Quiz" }));
    await waitFor(() => expect(createQuiz).toHaveBeenCalled());
    const saved = createQuiz.mock.calls[0][1];
    expect(saved.questions[0].explanation).toContain("Trích tài liệu #8: “Unit test kiểm tra một thành phần riêng lẻ.”");
    expect(saved.questions[0].sourceQuote).toBeUndefined();
  });

  it("blocks saving when an edited AI answer is absent from its source quote", async () => {
    getDocuments.mockResolvedValue([{ id: 8, fileName: "notes.pdf", processingStatus: "READY" }]);
    getAiStatus.mockResolvedValue({ ready: true, message: "AI sẵn sàng" });
    generateQuiz.mockResolvedValue({ title: "Ôn tập tự động", documentIds: [8], questions: [{ questionText: "Kiểm thử gì?", options: ["Unit test", "Integration", "System", "UI"], answerText: "Unit test", explanation: "Giải thích", sourceDocumentId: 8, sourceQuote: "Unit test kiểm tra một thành phần riêng lẻ." }] });
    renderQuiz(<QuizPage />);
    fireEvent.click(await screen.findByRole("checkbox", { name: "notes.pdf" }));
    fireEvent.click(screen.getByRole("button", { name: "Tạo quiz từ tài liệu" }));
    fireEvent.change(await screen.findByLabelText("Đáp án đúng"), { target: { value: "Integration" } });
    fireEvent.click(screen.getByRole("button", { name: "Lưu Quiz" }));
    expect(await screen.findByText(/Đáp án đã sửa không còn khớp/)).toBeTruthy();
    expect(createQuiz).not.toHaveBeenCalled();
  });
});
